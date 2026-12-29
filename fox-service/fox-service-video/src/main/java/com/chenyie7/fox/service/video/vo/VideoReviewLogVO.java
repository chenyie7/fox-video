package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频审核流水展示项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "视频审核流水展示项")
@Getter
@Setter
@ToString
public class VideoReviewLogVO {

    @Schema(description = "审核流水 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "动作：1 提交，2 通过，3 驳回，4 下架，5 恢复上架，6 撤回",
            example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer action;

    @Schema(description = "操作人类型：1 用户，2 管理员", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer operatorType;

    @Schema(description = "操作人 ID（用户 ID 或管理员 ID）", example = "10002", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long operatorId;

    @Schema(description = "审核意见或驳回/下架原因，无原因时为空串", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    private String reason;

    @Schema(description = "创建时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;
}
