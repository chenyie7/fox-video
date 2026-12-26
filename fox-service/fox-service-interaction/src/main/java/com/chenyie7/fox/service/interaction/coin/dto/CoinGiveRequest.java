package com.chenyie7.fox.service.interaction.coin.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CoinGiveRequest {

    /**
     * 投币目标类型，如 VIDEO
     */
    @NotBlank(message = "目标类型不能为空")
    private String targetType;

    /**
     * 投币目标 ID
     */
    @NotNull(message = "目标ID不能为空")
    private Long targetId;

    /**
     * 投币数量，只能为 1 或 2
     */
    @NotNull(message = "投币数量不能为空")
    @Min(value = 1, message = "投币数量只能为 1 或 2")
    @Max(value = 2, message = "投币数量只能为 1 或 2")
    private Integer coinAmount;
}
