package com.chenyie7.fox.service.interaction.like.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 点赞 / 取消点赞请求。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@Setter
@ToString
public class LikeRequest {

    /**
     * 目标类型枚举名，如 VIDEO
     */
    @NotBlank(message = "目标类型不能为空")
    @Size(max = 32, message = "目标类型长度不能超过 32 位")
    private String targetType;

    /**
     * 目标 ID
     */
    @NotNull(message = "目标 ID 不能为空")
    @Positive(message = "目标 ID 必须为正数")
    private Long targetId;
}
