package com.chenyie7.fox.service.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.interaction.api.CoinAccountApi;
import com.chenyie7.fox.service.interaction.api.CoinTargetResolver;
import com.chenyie7.fox.service.interaction.constant.CoinConstants;
import com.chenyie7.fox.service.interaction.dto.CoinGiveRequest;
import com.chenyie7.fox.service.interaction.dto.CoinLedgerQuery;
import com.chenyie7.fox.service.interaction.entity.CoinAccount;
import com.chenyie7.fox.service.interaction.entity.CoinLedger;
import com.chenyie7.fox.service.interaction.exception.CoinErrorCode;
import com.chenyie7.fox.service.interaction.mapper.CoinAccountMapper;
import com.chenyie7.fox.service.interaction.mapper.CoinLedgerMapper;
import com.chenyie7.fox.service.interaction.vo.CoinAccountVO;
import com.chenyie7.fox.service.interaction.vo.CoinGiveVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerPageVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerVO;
import com.chenyie7.fox.service.interaction.vo.CoinTargetVO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 投币服务：硬币账户、注册/登录赠送、投币事务与查询。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Service
@RequiredArgsConstructor
public class CoinService implements CoinAccountApi {

    private final CoinAccountMapper coinAccountMapper;

    private final CoinLedgerMapper coinLedgerMapper;

    private final SnowflakeId snowflakeId;

    private final CoinDateProvider coinDateProvider;

    private final ObjectProvider<CoinTargetResolver> coinTargetResolverProvider;

    /**
     * 注册赠送：建账户余额 10.0、置当日已领每日登录币并写 REGISTER_BONUS 流水；按 user_id 唯一索引幂等。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initOnRegister(Long userId) {
        Objects.requireNonNull(userId, "userId 不能为空");
        LocalDate today = coinDateProvider.today();
        CoinAccount account = newAccount(userId, CoinConstants.REGISTER_BONUS_COIN, today);
        int inserted = coinAccountMapper.insertIfAbsent(account);
        if (inserted == 0) {
            return;
        }
        insertLedger(userId, CoinConstants.BIZ_REGISTER_BONUS, CoinConstants.REGISTER_BONUS_COIN,
                null, null, null);
    }

    /**
     * 每日首次登录发放 1 个硬币：账户不存在先创建，对账户行加锁后校验当日是否已领。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void grantDailyLoginCoin(Long userId) {
        Objects.requireNonNull(userId, "userId 不能为空");
        LocalDate today = coinDateProvider.today();
        ensureAccountExists(userId);
        CoinAccount account = coinAccountMapper.selectForUpdate(userId);
        if (account == null || today.equals(account.getLastDailyRewardDate())) {
            return;
        }
        BigDecimal newBalance = account.getCoinBalance().add(CoinConstants.DAILY_LOGIN_COIN);
        coinAccountMapper.updateBalanceAndDailyRewardDate(account.getId(), newBalance, today);
        insertLedger(userId, CoinConstants.BIZ_DAILY_LOGIN, CoinConstants.DAILY_LOGIN_COIN,
                null, null, null);
    }

    /**
     * 投币事务：解析目标作者 → 禁止自投 → 确保双方账户存在 → 按 user_id 升序加锁 →
     * 校验单目标 2 币上限与余额 → 扣投币人余额并写 COIN_SPEND → 给作者加 10% 并写 AUTHOR_EARN。
     */
    @Transactional(rollbackFor = Exception.class)
    public CoinGiveVO giveCoin(Long userId, CoinGiveRequest request) {
        Objects.requireNonNull(userId, "userId 不能为空");
        validateGiveRequest(request);
        String targetType = StringUtils.trimToNull(request.getTargetType());
        Long targetId = request.getTargetId();
        int coinAmount = request.getCoinAmount();
        Long authorId = resolveTargetAuthor(targetType, targetId);
        if (userId.equals(authorId)) {
            throw new BizException(CoinErrorCode.CANNOT_COIN_SELF);
        }

        Long lowerUserId = Math.min(userId, authorId);
        Long higherUserId = Math.max(userId, authorId);
        ensureAccountExists(lowerUserId);
        ensureAccountExists(higherUserId);
        CoinAccount lowerAccount = coinAccountMapper.selectForUpdate(lowerUserId);
        CoinAccount higherAccount = coinAccountMapper.selectForUpdate(higherUserId);
        CoinAccount giverAccount = userId.equals(lowerUserId) ? lowerAccount : higherAccount;
        CoinAccount authorAccount = userId.equals(lowerUserId) ? higherAccount : lowerAccount;
        if (giverAccount == null || authorAccount == null) {
            throw new BizException(CommonErrorCode.BUSINESS_ERROR, "硬币账户不存在");
        }

        long alreadyCoins = coinLedgerMapper.sumUserTargetCoins(userId, targetType, targetId,
                CoinConstants.BIZ_COIN_SPEND);
        if (alreadyCoins + coinAmount > CoinConstants.MAX_COINS_PER_TARGET) {
            throw new BizException(CoinErrorCode.COIN_LIMIT_EXCEEDED);
        }

        BigDecimal coin = BigDecimal.valueOf(coinAmount)
                .setScale(CoinConstants.COIN_SCALE, RoundingMode.UNNECESSARY);
        BigDecimal giverBalance = giverAccount.getCoinBalance();
        if (giverBalance.compareTo(coin) < 0) {
            throw new BizException(CoinErrorCode.INSUFFICIENT_COIN);
        }
        BigDecimal earn = coin.multiply(CoinConstants.AUTHOR_EARN_RATE)
                .setScale(CoinConstants.COIN_SCALE, RoundingMode.HALF_UP);
        BigDecimal newGiverBalance = giverBalance.subtract(coin);
        BigDecimal newAuthorBalance = authorAccount.getCoinBalance().add(earn);

        coinAccountMapper.updateBalance(giverAccount.getId(), newGiverBalance);
        insertLedger(userId, CoinConstants.BIZ_COIN_SPEND, coin.negate(), targetType, targetId, authorId);
        coinAccountMapper.updateBalance(authorAccount.getId(), newAuthorBalance);
        insertLedger(authorId, CoinConstants.BIZ_AUTHOR_EARN, earn, targetType, targetId, userId);

        long totalCoins = coinLedgerMapper.sumTargetCoins(targetType, targetId,
                CoinConstants.BIZ_COIN_SPEND);
        CoinGiveVO vo = new CoinGiveVO();
        vo.setCoinBalance(newGiverBalance);
        vo.setCoinAmount(coinAmount);
        vo.setMyCoins(alreadyCoins + coinAmount);
        vo.setTotalCoins(totalCoins);
        return vo;
    }

    /**
     * 查询当前用户硬币余额，账户不存在时返回 0.0。
     */
    public CoinAccountVO getAccount(Long userId) {
        Objects.requireNonNull(userId, "userId 不能为空");
        CoinAccount account = coinAccountMapper.selectByUserId(userId);
        CoinAccountVO vo = new CoinAccountVO();
        vo.setCoinBalance(account == null ? CoinConstants.ZERO_COIN : account.getCoinBalance());
        return vo;
    }

    /**
     * 查询目标累计总投币数与当前用户已投数。
     */
    public CoinTargetVO getTargetCoins(Long userId, String targetType, Long targetId) {
        Objects.requireNonNull(userId, "userId 不能为空");
        String normalizedTargetType = StringUtils.trimToNull(targetType);
        if (normalizedTargetType == null || normalizedTargetType.length() > CoinConstants.MAX_TARGET_TYPE_LENGTH
                || targetId == null || targetId <= 0) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "投币目标参数不合法");
        }
        CoinTargetVO vo = new CoinTargetVO();
        vo.setTotalCoins(coinLedgerMapper.sumTargetCoins(normalizedTargetType, targetId,
                CoinConstants.BIZ_COIN_SPEND));
        vo.setMyCoins(coinLedgerMapper.sumUserTargetCoins(userId, normalizedTargetType, targetId,
                CoinConstants.BIZ_COIN_SPEND));
        return vo;
    }

    /**
     * 分页查询当前用户流水，按时间倒序。
     */
    public CoinLedgerPageVO listLedger(Long userId, CoinLedgerQuery query) {
        Objects.requireNonNull(userId, "userId 不能为空");
        Objects.requireNonNull(query, "query 不能为空");
        Page<CoinLedger> page = query.toPage();
        Page<CoinLedger> result = coinLedgerMapper.selectLedgerPage(page, userId);
        List<CoinLedgerVO> records = new ArrayList<>();
        long total = 0L;
        if (result != null) {
            total = result.getTotal();
            if (result.getRecords() != null) {
                for (CoinLedger ledger : result.getRecords()) {
                    if (ledger != null) {
                        records.add(CoinLedgerVO.from(ledger));
                    }
                }
            }
        }
        return CoinLedgerPageVO.of(records, total, page.getCurrent(), page.getSize());
    }

    private void validateGiveRequest(CoinGiveRequest request) {
        if (request == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "投币请求不能为空");
        }
        String targetType = StringUtils.trimToNull(request.getTargetType());
        if (targetType == null || targetType.length() > CoinConstants.MAX_TARGET_TYPE_LENGTH) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "目标类型不合法");
        }
        if (request.getTargetId() == null || request.getTargetId() <= 0) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "目标ID不合法");
        }
        Integer coinAmount = request.getCoinAmount();
        if (coinAmount == null
                || coinAmount < CoinConstants.MIN_COIN_AMOUNT
                || coinAmount > CoinConstants.MAX_COIN_AMOUNT) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "投币数量只能为 1 或 2");
        }
    }

    private Long resolveTargetAuthor(String targetType, Long targetId) {
        CoinTargetResolver resolver = findResolver(targetType);
        if (resolver == null) {
            throw new BizException(CoinErrorCode.TARGET_NOT_FOUND);
        }
        Long authorId = resolver.resolveAuthorId(targetId);
        if (authorId == null) {
            throw new BizException(CoinErrorCode.TARGET_NOT_FOUND);
        }
        return authorId;
    }

    private CoinTargetResolver findResolver(String targetType) {
        Iterator<CoinTargetResolver> iterator = coinTargetResolverProvider.orderedStream().iterator();
        while (iterator.hasNext()) {
            CoinTargetResolver resolver = iterator.next();
            if (targetType.equals(resolver.targetType())) {
                return resolver;
            }
        }
        return null;
    }

    private void ensureAccountExists(Long userId) {
        CoinAccount account = newAccount(userId, CoinConstants.ZERO_COIN, null);
        coinAccountMapper.insertIfAbsent(account);
    }

    private CoinAccount newAccount(Long userId, BigDecimal coinBalance, LocalDate lastDailyRewardDate) {
        CoinAccount account = new CoinAccount();
        account.setId(snowflakeId.generate());
        account.setUserId(userId);
        account.setCoinBalance(coinBalance);
        account.setLastDailyRewardDate(lastDailyRewardDate);
        return account;
    }

    private void insertLedger(Long userId, String bizType, BigDecimal coinAmount,
                              String targetType, Long targetId, Long counterpartUserId) {
        CoinLedger ledger = new CoinLedger();
        ledger.setUserId(userId);
        ledger.setBizType(bizType);
        ledger.setCoinAmount(coinAmount);
        ledger.setTargetType(targetType);
        ledger.setTargetId(targetId);
        ledger.setCounterpartUserId(counterpartUserId);
        coinLedgerMapper.insert(ledger);
    }
}
