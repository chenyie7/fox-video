package com.chenyie7.fox.service.interaction.dto;

import com.chenyie7.fox.service.interaction.constant.LikeTargetTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
@Schema(description = "点赞 / 取消点赞请求")
public class LikeRequest {

    /**
     * 目标类型：VIDEO（视频）
     */
    @Schema(description = "目标类型：目前已支持 VIDEO（视频），区分大小写",
            example = "VIDEO", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private LikeTargetTypeEnum targetType;

    /**
     * 目标 ID
     */
    @Schema(description = "目标 ID，须为正数", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    @Positive
    private Long targetId;
}
