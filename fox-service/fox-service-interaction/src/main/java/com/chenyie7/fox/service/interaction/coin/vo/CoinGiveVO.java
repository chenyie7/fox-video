package com.chenyie7.fox.service.interaction.coin.vo;

import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 投币结果。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
public class CoinGiveVO {

    /**
     * 投币人最新硬币余额
     */
    private BigDecimal coinBalance;

    /**
     * 本次投币数量
     */
    private int coinAmount;

    /**
     * 当前用户对该目标累计已投硬币数
     */
    private long myCoins;

    /**
     * 该目标累计总投币数
     */
    private long totalCoins;
}
