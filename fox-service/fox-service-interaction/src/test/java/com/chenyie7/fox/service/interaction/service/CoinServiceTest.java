package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.service.config.api.SystemConfigApi;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.interaction.api.CoinTargetResolver;
import com.chenyie7.fox.service.interaction.constant.CoinConstants;
import com.chenyie7.fox.service.interaction.dto.CoinGiveRequest;
import com.chenyie7.fox.service.interaction.dto.CoinLedgerQuery;
import com.chenyie7.fox.service.interaction.entity.CoinAccount;
import com.chenyie7.fox.service.interaction.entity.CoinLedger;
import com.chenyie7.fox.service.interaction.exception.CoinErrorCodeEnum;
import com.chenyie7.fox.service.interaction.mapper.CoinAccountMapper;
import com.chenyie7.fox.service.interaction.mapper.CoinLedgerMapper;
import com.chenyie7.fox.service.interaction.vo.CoinAccountVO;
import com.chenyie7.fox.service.interaction.vo.CoinGiveVO;
import com.chenyie7.fox.service.interaction.vo.CoinLedgerPageVO;
import com.chenyie7.fox.service.interaction.vo.CoinTargetVO;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

/**
 * {@link CoinService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class CoinServiceTest {

    private static final long USER_ID = 10L;

    private static final long AUTHOR_ID = 20L;

    private static final long TARGET_ID = 100L;

    private static final String VIDEO = "VIDEO";

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 27);

    @Mock
    private CoinAccountMapper coinAccountMapper;

    @Mock
    private CoinLedgerMapper coinLedgerMapper;

    @Mock
    private SnowflakeId snowflakeId;

    @Mock
    private CoinDateProvider coinDateProvider;

    @Mock
    private CoinTargetResolver targetResolver;

    @Mock
    private ObjectProvider<CoinTargetResolver> coinTargetResolverProvider;

    @Mock
    private SystemConfigApi systemConfigApi;

    private CoinService coinService;

    @BeforeEach
    void setUp() {
        lenient().when(targetResolver.targetType()).thenReturn(VIDEO);
        lenient().when(coinTargetResolverProvider.orderedStream()).thenReturn(Stream.of(targetResolver));
        lenient().when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_REGISTER_BONUS))
                .thenReturn(new BigDecimal("10.0"));
        lenient().when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_DAILY_LOGIN_BONUS))
                .thenReturn(new BigDecimal("1.0"));
        lenient().when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE))
                .thenReturn(new BigDecimal("0.1"));
        lenient().when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT)).thenReturn(1);
        lenient().when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT)).thenReturn(2);
        lenient().when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET))
                .thenReturn(2);
        coinService = new CoinService(coinAccountMapper, coinLedgerMapper, snowflakeId, coinDateProvider,
                coinTargetResolverProvider, systemConfigApi);
    }

    @Test
    void shouldCreateAccountWithRegisterBonusAndLedgerWhenAccountAbsent() {
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(1001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(1);

        coinService.initOnRegister(USER_ID);

        ArgumentCaptor<CoinAccount> accountCaptor = ArgumentCaptor.forClass(CoinAccount.class);
        verify(coinAccountMapper).insertIfAbsent(accountCaptor.capture());
        CoinAccount account = accountCaptor.getValue();
        assertEquals(1001L, account.getId());
        assertEquals(USER_ID, account.getUserId());
        assertAmount("10.0", account.getCoinBalance());
        assertEquals(TODAY, account.getLastDailyRewardDate());

        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper).insert(ledgerCaptor.capture());
        CoinLedger ledger = ledgerCaptor.getValue();
        assertEquals(USER_ID, ledger.getUserId());
        assertEquals(CoinConstants.BIZ_REGISTER_BONUS, ledger.getBizType());
        assertAmount("10.0", ledger.getCoinAmount());
        assertNull(ledger.getTargetType());
        assertNull(ledger.getTargetId());
        assertNull(ledger.getCounterpartUserId());
    }

    @Test
    void shouldNotGrantRegisterBonusAgainWhenAccountAlreadyExists() {
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(1001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);

        coinService.initOnRegister(USER_ID);

        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldGrantDailyCoinAndLedgerWhenNotRewardedToday() {
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(2001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        CoinAccount account = account(301L, USER_ID, new BigDecimal("5.0"));
        account.setLastDailyRewardDate(TODAY.minusDays(1));
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(account);

        coinService.grantDailyLoginCoin(USER_ID);

        ArgumentCaptor<CoinAccount> insertedCaptor = ArgumentCaptor.forClass(CoinAccount.class);
        verify(coinAccountMapper).insertIfAbsent(insertedCaptor.capture());
        assertAmount("0.0", insertedCaptor.getValue().getCoinBalance());
        assertNull(insertedCaptor.getValue().getLastDailyRewardDate());
        verify(coinAccountMapper).updateBalanceAndDailyRewardDate(301L, new BigDecimal("6.0"), TODAY);

        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper).insert(ledgerCaptor.capture());
        CoinLedger ledger = ledgerCaptor.getValue();
        assertEquals(USER_ID, ledger.getUserId());
        assertEquals(CoinConstants.BIZ_DAILY_LOGIN, ledger.getBizType());
        assertAmount("1.0", ledger.getCoinAmount());
        assertNull(ledger.getTargetType());
    }

    @Test
    void shouldSkipDailyCoinWhenAlreadyRewardedToday() {
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(2001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        CoinAccount account = account(301L, USER_ID, new BigDecimal("5.0"));
        account.setLastDailyRewardDate(TODAY);
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(account);

        coinService.grantDailyLoginCoin(USER_ID);

        verify(coinAccountMapper, never()).updateBalanceAndDailyRewardDate(any(), any(), any());
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldSkipDailyCoinWhenLockedAccountMissing() {
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(2001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(null);

        coinService.grantDailyLoginCoin(USER_ID);

        verify(coinAccountMapper, never()).updateBalanceAndDailyRewardDate(any(), any(), any());
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldUseConfiguredRegisterBonusWhenInitOnRegister() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_REGISTER_BONUS))
                .thenReturn(new BigDecimal("5.0"));
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(1001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(1);

        coinService.initOnRegister(USER_ID);

        ArgumentCaptor<CoinAccount> accountCaptor = ArgumentCaptor.forClass(CoinAccount.class);
        verify(coinAccountMapper).insertIfAbsent(accountCaptor.capture());
        assertAmount("5.0", accountCaptor.getValue().getCoinBalance());
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper).insert(ledgerCaptor.capture());
        assertEquals(CoinConstants.BIZ_REGISTER_BONUS, ledgerCaptor.getValue().getBizType());
        assertAmount("5.0", ledgerCaptor.getValue().getCoinAmount());
    }

    @Test
    void shouldSkipRegisterBonusLedgerWhenConfiguredBonusIsZero() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_REGISTER_BONUS))
                .thenReturn(new BigDecimal("0.0"));
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(snowflakeId.generate()).thenReturn(1001L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(1);

        coinService.initOnRegister(USER_ID);

        ArgumentCaptor<CoinAccount> accountCaptor = ArgumentCaptor.forClass(CoinAccount.class);
        verify(coinAccountMapper).insertIfAbsent(accountCaptor.capture());
        assertAmount("0.0", accountCaptor.getValue().getCoinBalance());
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldUseConfiguredDailyLoginBonus() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_DAILY_LOGIN_BONUS))
                .thenReturn(new BigDecimal("2.5"));
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        CoinAccount account = account(301L, USER_ID, new BigDecimal("5.0"));
        account.setLastDailyRewardDate(TODAY.minusDays(1));
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(account);

        coinService.grantDailyLoginCoin(USER_ID);

        verify(coinAccountMapper).updateBalanceAndDailyRewardDate(301L, new BigDecimal("7.5"), TODAY);
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper).insert(ledgerCaptor.capture());
        assertEquals(CoinConstants.BIZ_DAILY_LOGIN, ledgerCaptor.getValue().getBizType());
        assertAmount("2.5", ledgerCaptor.getValue().getCoinAmount());
    }

    @Test
    void shouldMarkDailyRewardWithoutLedgerWhenConfiguredBonusIsZero() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_DAILY_LOGIN_BONUS))
                .thenReturn(new BigDecimal("0.0"));
        when(coinDateProvider.today()).thenReturn(TODAY);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        CoinAccount account = account(301L, USER_ID, new BigDecimal("5.0"));
        account.setLastDailyRewardDate(TODAY.minusDays(1));
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(account);

        coinService.grantDailyLoginCoin(USER_ID);

        verify(coinAccountMapper).updateBalanceAndDailyRewardDate(301L, new BigDecimal("5.0"), TODAY);
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldAcceptCoinAmountWithinConfiguredRange() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT)).thenReturn(5);
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET)).thenReturn(10);
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 0L);

        CoinGiveVO vo = coinService.giveCoin(USER_ID, giveRequest(5));

        assertEquals(Integer.valueOf(5), vo.getCoinAmount());
        assertAmount("5.0", vo.getCoinBalance());
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("0.5"));
    }

    @Test
    void shouldRejectCoinAmountBelowConfiguredMin() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT)).thenReturn(2);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectCoinAmountAboveConfiguredMax() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT)).thenReturn(5);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(6)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldUseConfiguredAuthorEarnRate() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE))
                .thenReturn(new BigDecimal("0.5"));
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(2L);
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 0L);

        coinService.giveCoin(USER_ID, giveRequest(2));

        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("8.0"));
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("1.0"));
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(2)).insert(ledgerCaptor.capture());
        assertAmount("1.0", ledgerCaptor.getAllValues().get(1).getCoinAmount());
    }

    @Test
    void shouldSkipAuthorEarnWhenConfiguredRateIsZero() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE))
                .thenReturn(new BigDecimal("0.0"));
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 0L);

        coinService.giveCoin(USER_ID, giveRequest(1));

        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("9.0"));
        verify(coinAccountMapper, never()).updateBalance(eq(21L), any());
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(1)).insert(ledgerCaptor.capture());
        assertEquals(CoinConstants.BIZ_COIN_SPEND, ledgerCaptor.getValue().getBizType());
    }

    @Test
    void shouldSkipAuthorEarnWhenRoundedEarnIsZero() {
        when(systemConfigApi.getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE))
                .thenReturn(new BigDecimal("0.04"));
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 0L);

        coinService.giveCoin(USER_ID, giveRequest(1));

        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("9.0"));
        verify(coinAccountMapper, never()).updateBalance(eq(21L), any());
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(1)).insert(ledgerCaptor.capture());
        assertEquals(CoinConstants.BIZ_COIN_SPEND, ledgerCaptor.getValue().getBizType());
    }

    @Test
    void shouldReadAllGiveConfigsBeforeAcquiringAccountLocks() {
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 0L);

        coinService.giveCoin(USER_ID, giveRequest(1));

        InOrder order = inOrder(systemConfigApi, coinAccountMapper);
        order.verify(systemConfigApi).getInt(SystemConfigKeyEnum.COIN_GIVE_MIN_AMOUNT);
        order.verify(systemConfigApi).getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_AMOUNT);
        order.verify(systemConfigApi).getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET);
        order.verify(systemConfigApi).getDecimal(SystemConfigKeyEnum.COIN_AUTHOR_EARN_RATE);
        order.verify(coinAccountMapper).selectForUpdate(USER_ID);
        order.verify(coinAccountMapper).selectForUpdate(AUTHOR_ID);
        verifyNoMoreInteractions(systemConfigApi);
    }

    @Test
    void shouldAllowGivingWhenWithinConfiguredMaxCoinsPerTarget() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET)).thenReturn(3);
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 1L);

        CoinGiveVO vo = coinService.giveCoin(USER_ID, giveRequest(2));

        assertEquals(3L, vo.getMyCoins());
        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("8.0"));
    }

    @Test
    void shouldRejectWhenConfiguredMaxCoinsPerTargetExceeded() {
        when(systemConfigApi.getInt(SystemConfigKeyEnum.COIN_GIVE_MAX_COINS_PER_TARGET)).thenReturn(3);
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 2L);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(2)));

        assertEquals(CoinErrorCodeEnum.COIN_LIMIT_EXCEEDED.getCode(), ex.getCode());
        verify(coinAccountMapper, never()).updateBalance(any(), any());
    }

    @Test
    void shouldDeductGiverAndCreditAuthorWhenOneCoinGiven() {
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID))
                .thenReturn(account(11L, USER_ID, new BigDecimal("10.0")));
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, new BigDecimal("0.5")));
        when(coinLedgerMapper.sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(0L);
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(1L);
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);

        CoinGiveVO vo = coinService.giveCoin(USER_ID, giveRequest(1));

        assertAmount("9.0", vo.getCoinBalance());
        assertEquals(Integer.valueOf(1), vo.getCoinAmount());
        assertEquals(1L, vo.getMyCoins());
        assertEquals(1L, vo.getTotalCoins());

        InOrder lockOrder = inOrder(coinAccountMapper);
        lockOrder.verify(coinAccountMapper).selectForUpdate(USER_ID);
        lockOrder.verify(coinAccountMapper).selectForUpdate(AUTHOR_ID);
        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("9.0"));
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("0.6"));

        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(2)).insert(ledgerCaptor.capture());
        List<CoinLedger> ledgers = ledgerCaptor.getAllValues();
        CoinLedger spend = ledgers.get(0);
        assertEquals(USER_ID, spend.getUserId());
        assertEquals(CoinConstants.BIZ_COIN_SPEND, spend.getBizType());
        assertAmount("-1.0", spend.getCoinAmount());
        assertEquals(VIDEO, spend.getTargetType());
        assertEquals(TARGET_ID, spend.getTargetId());
        assertEquals(AUTHOR_ID, spend.getCounterpartUserId());
        CoinLedger earn = ledgers.get(1);
        assertEquals(AUTHOR_ID, earn.getUserId());
        assertEquals(CoinConstants.BIZ_AUTHOR_EARN, earn.getBizType());
        assertAmount("0.1", earn.getCoinAmount());
        assertEquals(VIDEO, earn.getTargetType());
        assertEquals(TARGET_ID, earn.getTargetId());
        assertEquals(USER_ID, earn.getCounterpartUserId());
    }

    @Test
    void shouldDeductTwoCoinsAndCreditPointTwoWhenTwoCoinsGiven() {
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID))
                .thenReturn(account(11L, USER_ID, new BigDecimal("10.0")));
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, new BigDecimal("0.0")));
        when(coinLedgerMapper.sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(0L);
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(2L);
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);

        CoinGiveVO vo = coinService.giveCoin(USER_ID, giveRequest(2));

        assertAmount("8.0", vo.getCoinBalance());
        assertEquals(Integer.valueOf(2), vo.getCoinAmount());
        assertEquals(2L, vo.getMyCoins());
        verify(coinAccountMapper).updateBalance(11L, new BigDecimal("8.0"));
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("0.2"));
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(2)).insert(ledgerCaptor.capture());
        assertAmount("-2.0", ledgerCaptor.getAllValues().get(0).getCoinAmount());
        assertAmount("0.2", ledgerCaptor.getAllValues().get(1).getCoinAmount());
    }

    @Test
    void shouldAllowSecondOneCoinWhenAlreadyGivenOne() {
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID))
                .thenReturn(account(11L, USER_ID, new BigDecimal("1.5")));
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, new BigDecimal("1.0")));
        when(coinLedgerMapper.sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(1L);
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(2L);
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);

        CoinGiveVO vo = coinService.giveCoin(USER_ID, giveRequest(1));

        assertAmount("0.5", vo.getCoinBalance());
        assertEquals(2L, vo.getMyCoins());
        assertEquals(2L, vo.getTotalCoins());
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("1.1"));
    }

    @Test
    void shouldLockBothAccountsInAscendingUserIdOrderWhenGiverIdIsGreater() {
        long giverId = 30L;
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, new BigDecimal("5.0")));
        when(coinAccountMapper.selectForUpdate(giverId))
                .thenReturn(account(31L, giverId, new BigDecimal("3.0")));
        when(coinLedgerMapper.sumUserTargetCoins(giverId, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(0L);
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(1L);
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);

        CoinGiveVO vo = coinService.giveCoin(giverId, giveRequest(1));

        InOrder lockOrder = inOrder(coinAccountMapper);
        lockOrder.verify(coinAccountMapper).selectForUpdate(AUTHOR_ID);
        lockOrder.verify(coinAccountMapper).selectForUpdate(giverId);
        assertAmount("2.0", vo.getCoinBalance());
        verify(coinAccountMapper).updateBalance(31L, new BigDecimal("2.0"));
        verify(coinAccountMapper).updateBalance(21L, new BigDecimal("5.1"));
        ArgumentCaptor<CoinLedger> ledgerCaptor = ArgumentCaptor.forClass(CoinLedger.class);
        verify(coinLedgerMapper, times(2)).insert(ledgerCaptor.capture());
        assertEquals(giverId, ledgerCaptor.getAllValues().get(0).getUserId());
        assertEquals(AUTHOR_ID, ledgerCaptor.getAllValues().get(0).getCounterpartUserId());
        assertEquals(AUTHOR_ID, ledgerCaptor.getAllValues().get(1).getUserId());
        assertEquals(giverId, ledgerCaptor.getAllValues().get(1).getCounterpartUserId());
    }

    @Test
    void shouldRejectWhenCoinAmountExceedsTargetLimit() {
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 2L);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CoinErrorCodeEnum.COIN_LIMIT_EXCEEDED.getCode(), ex.getCode());
        verify(coinAccountMapper, never()).updateBalance(any(), any());
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldRejectWhenAlreadyGivenOneAndRequestingTwo() {
        prepareGiveAccounts(new BigDecimal("10.0"), new BigDecimal("0.0"), 1L);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(2)));

        assertEquals(CoinErrorCodeEnum.COIN_LIMIT_EXCEEDED.getCode(), ex.getCode());
        verify(coinAccountMapper, never()).updateBalance(any(), any());
    }

    @Test
    void shouldRejectWhenBalanceIsFractionalLessThanOne() {
        prepareGiveAccounts(new BigDecimal("0.2"), new BigDecimal("0.0"), 0L);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CoinErrorCodeEnum.INSUFFICIENT_COIN.getCode(), ex.getCode());
        verify(coinAccountMapper, never()).updateBalance(any(), any());
        verify(coinLedgerMapper, never()).insert(any(CoinLedger.class));
    }

    @Test
    void shouldRejectSelfCoinWhenAuthorIsCurrentUser() {
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(USER_ID);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CoinErrorCodeEnum.CANNOT_COIN_SELF.getCode(), ex.getCode());
        verifyNoInteractions(coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectTargetNotFoundWhenNoResolverRegistered() {
        CoinService serviceWithoutResolver = new CoinService(coinAccountMapper, coinLedgerMapper,
                snowflakeId, coinDateProvider, emptyResolverProvider(), systemConfigApi);

        BizException ex = assertThrows(BizException.class,
                () -> serviceWithoutResolver.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CoinErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectTargetNotFoundWhenResolverReturnsNull() {
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CoinErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectIllegalCoinAmountBeforeResolvingTarget() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(3)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectZeroCoinAmountBeforeResolvingTarget() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(0)));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectNullCoinAmountBeforeResolvingTarget() {
        CoinGiveRequest request = giveRequest(1);
        request.setCoinAmount(null);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectBlankTargetTypeWhenGivingCoin() {
        CoinGiveRequest request = giveRequest(1);
        request.setTargetType("  ");

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectTooLongTargetTypeWhenGivingCoin() {
        CoinGiveRequest request = giveRequest(1);
        request.setTargetType("A".repeat(CoinConstants.MAX_TARGET_TYPE_LENGTH + 1));

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectMissingTargetIdWhenGivingCoin() {
        CoinGiveRequest request = giveRequest(1);
        request.setTargetId(null);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectNonPositiveTargetIdWhenGivingCoin() {
        CoinGiveRequest request = giveRequest(1);
        request.setTargetId(0L);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, request));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldRejectNullRequestWhenGivingCoin() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, null));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(targetResolver, coinAccountMapper, coinLedgerMapper);
    }

    @Test
    void shouldThrowBusinessErrorWhenLockedAccountMissing() {
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID)).thenReturn(null);
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, new BigDecimal("0.0")));
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);

        BizException ex = assertThrows(BizException.class,
                () -> coinService.giveCoin(USER_ID, giveRequest(1)));

        assertEquals(CommonErrorCodeEnum.BUSINESS_ERROR.getCode(), ex.getCode());
        verify(coinAccountMapper, never()).updateBalance(any(), any());
    }

    @Test
    void shouldReturnCurrentBalanceWhenAccountExists() {
        when(coinAccountMapper.selectByUserId(USER_ID))
                .thenReturn(account(301L, USER_ID, new BigDecimal("3.2")));

        CoinAccountVO vo = coinService.getAccount(USER_ID);

        assertAmount("3.2", vo.getCoinBalance());
    }

    @Test
    void shouldReturnZeroBalanceWhenAccountMissing() {
        when(coinAccountMapper.selectByUserId(USER_ID)).thenReturn(null);

        CoinAccountVO vo = coinService.getAccount(USER_ID);

        assertAmount("0.0", vo.getCoinBalance());
    }

    @Test
    void shouldReturnTargetTotalsWhenQueryingTargetCoins() {
        when(coinLedgerMapper.sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(5L);
        when(coinLedgerMapper.sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(2L);

        CoinTargetVO vo = coinService.getTargetCoins(USER_ID, VIDEO, TARGET_ID);

        assertEquals(5L, vo.getTotalCoins());
        assertEquals(2L, vo.getMyCoins());
        verify(coinLedgerMapper).sumTargetCoins(VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND);
        verify(coinLedgerMapper).sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND);
    }

    @Test
    void shouldRejectBlankTargetTypeWhenQueryingTargetCoins() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.getTargetCoins(USER_ID, " ", TARGET_ID));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(coinLedgerMapper);
    }

    @Test
    void shouldRejectTooLongTargetTypeWhenQueryingTargetCoins() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.getTargetCoins(USER_ID,
                        "A".repeat(CoinConstants.MAX_TARGET_TYPE_LENGTH + 1), TARGET_ID));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(coinLedgerMapper);
    }

    @Test
    void shouldRejectMissingTargetIdWhenQueryingTargetCoins() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.getTargetCoins(USER_ID, VIDEO, null));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(coinLedgerMapper);
    }

    @Test
    void shouldRejectNonPositiveTargetIdWhenQueryingTargetCoins() {
        BizException ex = assertThrows(BizException.class,
                () -> coinService.getTargetCoins(USER_ID, VIDEO, -1L));

        assertEquals(CommonErrorCodeEnum.BAD_REQUEST.getCode(), ex.getCode());
        verifyNoInteractions(coinLedgerMapper);
    }

    @Test
    void shouldMapLedgerRecordsAndPaginationWhenListingLedger() {
        CoinLedger ledger = new CoinLedger();
        ledger.setId(99L);
        ledger.setUserId(USER_ID);
        ledger.setBizType(CoinConstants.BIZ_DAILY_LOGIN);
        ledger.setCoinAmount(new BigDecimal("1.0"));
        ledger.setCreateTime(LocalDateTime.of(2026, 12, 27, 10, 0));
        Page<CoinLedger> resultPage = new Page<>(2, 10);
        resultPage.setTotal(3L);
        resultPage.setRecords(Arrays.asList(ledger, null));
        when(coinLedgerMapper.selectLedgerPage(any(Page.class), eq(USER_ID))).thenReturn(resultPage);
        CoinLedgerQuery query = new CoinLedgerQuery();
        query.setPageNum(2);
        query.setPageSize(10);

        CoinLedgerPageVO vo = coinService.listLedger(USER_ID, query);

        assertEquals(1, vo.getRecords().size());
        assertEquals(3L, vo.getTotal());
        assertEquals(2L, vo.getPageNum());
        assertEquals(10L, vo.getPageSize());
        assertEquals(99L, vo.getRecords().get(0).getId());
        assertEquals(CoinConstants.BIZ_DAILY_LOGIN, vo.getRecords().get(0).getBizType());
        assertAmount("1.0", vo.getRecords().get(0).getCoinAmount());
        assertEquals(LocalDateTime.of(2026, 12, 27, 10, 0), vo.getRecords().get(0).getCreateTime());
    }

    @Test
    void shouldReturnEmptyPageWhenMapperReturnsNull() {
        when(coinLedgerMapper.selectLedgerPage(any(Page.class), eq(USER_ID))).thenReturn(null);

        CoinLedgerPageVO vo = coinService.listLedger(USER_ID, new CoinLedgerQuery());

        assertTrue(vo.getRecords().isEmpty());
        assertEquals(0L, vo.getTotal());
        assertEquals(1L, vo.getPageNum());
        assertEquals(20L, vo.getPageSize());
    }

    @Test
    void shouldThrowNpeWhenInitOnRegisterUserIdNull() {
        assertThrows(NullPointerException.class, () -> coinService.initOnRegister(null));
    }

    @Test
    void shouldThrowNpeWhenGrantDailyLoginCoinUserIdNull() {
        assertThrows(NullPointerException.class, () -> coinService.grantDailyLoginCoin(null));
    }

    @Test
    void shouldThrowNpeWhenGiveCoinUserIdNull() {
        assertThrows(NullPointerException.class, () -> coinService.giveCoin(null, giveRequest(1)));
    }

    @Test
    void shouldThrowNpeWhenListLedgerQueryNull() {
        assertThrows(NullPointerException.class, () -> coinService.listLedger(USER_ID, null));
    }

    @Test
    void shouldThrowNpeWhenGetAccountUserIdNull() {
        assertThrows(NullPointerException.class, () -> coinService.getAccount(null));
        verifyNoInteractions(coinAccountMapper);
    }

    @Test
    void shouldThrowNpeWhenGetTargetCoinsUserIdNull() {
        assertThrows(NullPointerException.class,
                () -> coinService.getTargetCoins(null, VIDEO, TARGET_ID));
        verifyNoInteractions(coinLedgerMapper);
    }

    @Test
    void shouldThrowNpeWhenListLedgerUserIdNull() {
        assertThrows(NullPointerException.class,
                () -> coinService.listLedger(null, new CoinLedgerQuery()));
        verifyNoInteractions(coinLedgerMapper);
    }

    private void prepareGiveAccounts(BigDecimal giverBalance, BigDecimal authorBalance, long alreadyCoins) {
        when(snowflakeId.generate()).thenReturn(1001L, 1002L);
        when(coinAccountMapper.insertIfAbsent(any(CoinAccount.class))).thenReturn(0);
        when(coinAccountMapper.selectForUpdate(USER_ID))
                .thenReturn(account(11L, USER_ID, giverBalance));
        when(coinAccountMapper.selectForUpdate(AUTHOR_ID))
                .thenReturn(account(21L, AUTHOR_ID, authorBalance));
        when(coinLedgerMapper.sumUserTargetCoins(USER_ID, VIDEO, TARGET_ID, CoinConstants.BIZ_COIN_SPEND)).thenReturn(alreadyCoins);
        when(targetResolver.resolveAuthorId(TARGET_ID)).thenReturn(AUTHOR_ID);
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<CoinTargetResolver> emptyResolverProvider() {
        ObjectProvider<CoinTargetResolver> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenReturn(Stream.empty());
        return provider;
    }

    private CoinAccount account(Long id, Long userId, BigDecimal balance) {
        CoinAccount account = new CoinAccount();
        account.setId(id);
        account.setUserId(userId);
        account.setCoinBalance(balance);
        return account;
    }

    private static void assertAmount(String expected, BigDecimal actual) {
        assertNotNull(actual);
        BigDecimal expectedValue = new BigDecimal(expected);
        assertEquals(0, expectedValue.compareTo(actual),
                "amount value mismatch, expected=" + expected + ", actual=" + actual);
        assertEquals(expectedValue.scale(), actual.scale(),
                "amount scale mismatch, expected=" + expected + ", actual=" + actual);
    }

    private CoinGiveRequest giveRequest(int coinAmount) {
        CoinGiveRequest request = new CoinGiveRequest();
        request.setTargetType(VIDEO);
        request.setTargetId(TARGET_ID);
        request.setCoinAmount(coinAmount);
        return request;
    }
}
