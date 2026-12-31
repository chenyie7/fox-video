package com.chenyie7.fox.service.interaction.constant;

import java.math.BigDecimal;

/**
 * 投币功能常量。
 * <p>
 * 仅保留历史数据契约（目标类型、流水业务类型）与金额精度等固定常量；
 * 注册/登录赠送、作者收益比例、单次投币限额、单目标累计上限等可调业务参数由系统配置提供。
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
     * 零余额
     */
    public static final BigDecimal ZERO_COIN = new BigDecimal("0.0");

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
