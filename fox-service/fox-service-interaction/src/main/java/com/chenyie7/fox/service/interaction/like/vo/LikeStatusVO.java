package com.chenyie7.fox.service.interaction.like.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 点赞状态：当前用户是否已赞及目标点赞数。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Getter
@ToString
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Schema(description = "点赞状态：当前用户是否已赞及目标点赞数")
public class LikeStatusVO {

    /**
     * 当前用户是否已点赞；匿名或未点赞为 false
     */
    @Schema(description = "当前用户是否已点赞；未点赞为 false", example = "true",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private final boolean liked;

    /**
     * 目标点赞数，基本类型 long 保持数字输出
     */
    @Schema(description = "目标点赞数，最小为 0", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
    private final long likeCount;

    public static LikeStatusVO of(boolean liked, long likeCount) {
        return new LikeStatusVO(liked, likeCount);
    }
}
