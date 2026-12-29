package com.chenyie7.fox.service.interaction.coin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 投币目标统计结果。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
@Schema(description = "投币目标统计结果")
public class CoinTargetVO {

    /**
     * 目标累计总投币数（统计数值使用基本类型，保证 JSON 序列化为数字而非字符串）
     */
    @Schema(description = "目标累计总投币数", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private long totalCoins;

    /**
     * 当前用户对该目标累计已投硬币数（统计数值使用基本类型，保证 JSON 序列化为数字而非字符串）
     */
    @Schema(description = "当前用户对该目标累计已投硬币数，最大为 2", example = "2",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private long myCoins;
}
