package com.chenyie7.fox.service.interaction.coin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户硬币账户，一个用户一行。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("fox_coin_account")
public class CoinAccount extends BaseEntity {

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 硬币余额，一位小数
     */
    private BigDecimal coinBalance;

    /**
     * 最近一次每日登录送币的自然日
     */
    private LocalDate lastDailyRewardDate;
}
