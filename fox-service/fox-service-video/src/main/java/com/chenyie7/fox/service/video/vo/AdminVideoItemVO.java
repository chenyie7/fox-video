package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频列表项。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端视频列表项")
@Getter
@Setter
@ToString
public class AdminVideoItemVO {

    @Schema(description = "稿件 ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;

    @Schema(description = "视频标题，未填写时为空串", example = "我的第一支视频", requiredMode = Schema.RequiredMode.REQUIRED)
    private String title;

    @Schema(description = "封面展示地址，由 base-url 拼接封面相对路径；无封面或路径非法时为空串",
            example = "https://cdn.example.com/static/video/cover.png", requiredMode = Schema.RequiredMode.REQUIRED)
    private String coverUrl;

    @Schema(description = "作者信息，用户不存在时降级为「用户已注销」", requiredMode = Schema.RequiredMode.REQUIRED)
    private AdminVideoAuthorVO author;

    @Schema(description = "分类 ID，0 表示未选择分类", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long categoryId;

    @Schema(description = "分类名称，未选择分类或分类不存在时为空串（已删除分类仍可展示历史名称）",
            example = "音乐", requiredMode = Schema.RequiredMode.REQUIRED)
    private String categoryName;

    @Schema(description = "状态：0 草稿，1 待审核，2 已通过，3 已驳回，4 已下架", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    @Schema(description = "播放次数", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private long viewCount;

    @Schema(description = "最近一次审核通过发布时间，未发布时为空（可空）",
            example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private LocalDateTime publishTime;

    @Schema(description = "驳回或下架原因，无原因时为空串", example = "", requiredMode = Schema.RequiredMode.REQUIRED)
    private String rejectReason;

    @Schema(description = "最近一次审核管理员 ID，未审核时为 0", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long reviewAdminId;

    @Schema(description = "最近一次审核时间，未审核时为空（可空）",
            example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private LocalDateTime reviewTime;

    @Schema(description = "创建时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;
}
