package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.constant.CoinConstants;
import io.swagger.v3.oas.annotations.media.Schema;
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
    @NotBlank
    @Size(max = CoinConstants.MAX_TARGET_TYPE_LENGTH)
    private String targetType;

    /**
     * 投币目标 ID
     */
    @Schema(description = "投币目标 ID，须为正数", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    @Positive
    private Long targetId;

    /**
     * 投币数量，取值范围由系统配置 coin.give.min-amount ~ coin.give.max-amount 决定（默认 1~2）
     */
    @Schema(description = "投币数量，取值范围由系统配置 coin.give.min-amount ~ coin.give.max-amount 决定（默认 1~2）",
            example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private Integer coinAmount;
}
