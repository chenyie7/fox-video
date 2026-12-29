package com.chenyie7.fox.service.interaction.coin.dto;

import com.chenyie7.fox.service.interaction.coin.constant.CoinConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 投币请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
@Schema(description = "投币请求")
public class CoinGiveRequest {

    /**
     * 投币目标类型，如 VIDEO
     */
    @Schema(description = "投币目标类型，目前仅支持 VIDEO（视频），最长 32 位", example = "VIDEO",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "目标类型不能为空")
    @Size(max = CoinConstants.MAX_TARGET_TYPE_LENGTH, message = "目标类型长度不能超过 32 位")
    private String targetType;

    /**
     * 投币目标 ID
     */
    @Schema(description = "投币目标 ID，须为正数", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "目标ID不能为空")
    @Positive(message = "目标ID必须为正数")
    private Long targetId;

    /**
     * 投币数量，只能为 1 或 2
     */
    @Schema(description = "投币数量，只能为 1 或 2", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "投币数量不能为空")
    @Min(value = CoinConstants.MIN_COIN_AMOUNT, message = "投币数量只能为 1 或 2")
    @Max(value = CoinConstants.MAX_COIN_AMOUNT, message = "投币数量只能为 1 或 2")
    private Integer coinAmount;
}
