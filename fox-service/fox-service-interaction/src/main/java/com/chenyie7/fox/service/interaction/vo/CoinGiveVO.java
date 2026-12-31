package com.chenyie7.fox.service.interaction.vo;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "投币结果")
public class CoinGiveVO {

    /**
     * 投币人最新硬币余额
     */
    @Schema(description = "投币人投币后的最新硬币余额，保留 1 位小数", example = "8.0",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal coinBalance;

    /**
     * 本次投币数量
     */
    @Schema(description = "本次投币数量，取值范围由系统配置 coin.give.min-amount ~ coin.give.max-amount 控制（默认 1~2）",
            example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer coinAmount;

    /**
     * 当前用户对该目标累计已投硬币数（统计数值使用基本类型，保证 JSON 序列化为数字而非字符串）
     */
    @Schema(description = "当前用户对该目标累计已投硬币数，不超过 coin.give.max-coins-per-target（默认 2）", example = "2",
            requiredMode = Schema.RequiredMode.REQUIRED)
    // Alibaba-Java: 豁免原因——统计数值使用基本类型 long，在 JacksonConfig 下输出 JSON 数字而非字符串，且允许为 0
    private long myCoins;

    /**
     * 该目标累计总投币数（统计数值使用基本类型，保证 JSON 序列化为数字而非字符串）
     */
    @Schema(description = "该目标累计总投币数", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    // Alibaba-Java: 豁免原因——统计数值使用基本类型 long，在 JacksonConfig 下输出 JSON 数字而非字符串，且允许为 0
    private long totalCoins;
}
