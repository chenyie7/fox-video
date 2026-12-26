package com.chenyie7.fox.service.interaction.coin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.interaction.coin.entity.CoinAccount;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 硬币账户 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface CoinAccountMapper extends BaseMapper<CoinAccount> {

    /**
     * 账户不存在时插入，已存在时忽略（依赖 user_id 唯一索引幂等）。
     *
     * @param account 待插入账户
     * @return 实际插入行数：1 表示新建，0 表示已存在
     */
    int insertIfAbsent(CoinAccount account);

    /**
     * 按用户 ID 查询账户。
     *
     * @param userId 用户 ID
     * @return 账户，不存在返回 null
     */
    CoinAccount selectByUserId(@Param("userId") Long userId);

    /**
     * 按用户 ID 查询账户并加行锁（SELECT ... FOR UPDATE）。
     *
     * @param userId 用户 ID
     * @return 账户，不存在返回 null
     */
    CoinAccount selectForUpdate(@Param("userId") Long userId);

    /**
     * 更新余额。
     *
     * @param id          账户主键
     * @param coinBalance 新余额
     * @return 更新行数
     */
    int updateBalance(@Param("id") Long id, @Param("coinBalance") BigDecimal coinBalance);

    /**
     * 更新余额与最近一次每日登录送币日期。
     *
     * @param id                  账户主键
     * @param coinBalance         新余额
     * @param lastDailyRewardDate 送币自然日
     * @return 更新行数
     */
    int updateBalanceAndDailyRewardDate(@Param("id") Long id,
                                        @Param("coinBalance") BigDecimal coinBalance,
                                        @Param("lastDailyRewardDate") LocalDate lastDailyRewardDate);
}
