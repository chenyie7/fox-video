package com.chenyie7.fox.service.interaction.coin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 硬币账户信息。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
@Schema(description = "硬币账户信息")
public class CoinAccountVO {

    /**
     * 硬币余额
     */
    @Schema(description = "硬币余额，保留 1 位小数；账户不存在时为 0.0", example = "10.0",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal coinBalance;
}
