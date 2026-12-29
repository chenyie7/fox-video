package com.chenyie7.fox.service.interaction.coin.constant;

import java.math.BigDecimal;

/**
 * 投币功能常量。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public final class CoinConstants {

    /**
     * 投币目标类型：视频
     */
    public static final String TARGET_TYPE_VIDEO = "VIDEO";

    /**
     * 流水业务类型：注册赠送
     */
    public static final String BIZ_REGISTER_BONUS = "REGISTER_BONUS";

    /**
     * 流水业务类型：每日登录赠送
     */
    public static final String BIZ_DAILY_LOGIN = "DAILY_LOGIN";

    /**
     * 流水业务类型：投币支出
     */
    public static final String BIZ_COIN_SPEND = "COIN_SPEND";

    /**
     * 流水业务类型：作者收益
     */
    public static final String BIZ_AUTHOR_EARN = "AUTHOR_EARN";

    /**
     * 注册赠送硬币数
     */
    public static final BigDecimal REGISTER_BONUS_COIN = new BigDecimal("10.0");

    /**
     * 每日登录赠送硬币数
     */
    public static final BigDecimal DAILY_LOGIN_COIN = new BigDecimal("1.0");

    /**
     * 零余额
     */
    public static final BigDecimal ZERO_COIN = new BigDecimal("0.0");

    /**
     * 作者收益比例：投币额的 10%
     */
    public static final BigDecimal AUTHOR_EARN_RATE = new BigDecimal("0.1");

    /**
     * 单次投币最少硬币数
     */
    public static final int MIN_COIN_AMOUNT = 1;

    /**
     * 单次投币最多硬币数
     */
    public static final int MAX_COIN_AMOUNT = 2;

    /**
     * 同一用户对同一目标累计最多可投硬币数
     */
    public static final int MAX_COINS_PER_TARGET = 2;

    /**
     * 硬币金额小数位数
     */
    public static final int COIN_SCALE = 1;

    /**
     * 投币目标类型最大长度（与 fox_coin_ledger.target_type 列定义一致）
     */
    public static final int MAX_TARGET_TYPE_LENGTH = 32;

    private CoinConstants() {
    }
}
