package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 编辑视频稿件请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "编辑视频稿件请求")
@Getter
@Setter
@ToString
public class VideoUpdateRequest {

    /**
     * 稿件 ID
     */
    @NotNull
    @Schema(description = "稿件 ID，须为当前登录用户名下稿件，已下架稿件不可编辑",
            example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long videoId;

    /**
     * 标题最终值
     */
    @Size(max = 100)
    @Schema(description = "标题最终值（覆盖原值），可为空，最长 100 字",
            example = "更新后的标题", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String title;

    /**
     * 简介最终值
     */
    @Size(max = 2000)
    @Schema(description = "简介最终值（覆盖原值），可为空，最长 2000 字",
            example = "更新后的简介", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String intro;

    /**
     * 分类 ID 最终值，未选择传 0 或 null
     */
    @Schema(description = "分类 ID 最终值，未选择传 0 或不传；传非 0 值时须为未删除分类",
            example = "10001", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long categoryId;

    /**
     * 新封面文件编号，不传表示不变
     */
    @Schema(description = "新封面文件编号（已完成上传，场景 VIDEO_COVER），不传表示保持原封面",
            example = "6f1e2d3c4b5a69788796a5b4c3d2e1f0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String coverFileNo;

    /**
     * 新视频源文件编号，不传表示不变
     */
    @Schema(description = "新视频源文件编号（已完成上传，场景 VIDEO_SOURCE），不传表示保持原视频源；"
            + "已通过稿件更换视频源将自动转为待审核并清空驳回/下架原因",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String sourceFileNo;

    /**
     * 标签全量替换列表，不传（null）表示不变，空列表表示清空
     */
    @Schema(description = "标签全量替换列表；不传（null）表示不变，空列表表示清空；"
            + "每个标签去首尾空白后不可为空且不可含控制字符，自动去重；单个长度与数量上限由系统配置 "
            + "video.tag.max-length（默认 20 字）、video.tag.max-count（默认 5 个）控制",
            example = "[\"旅行\"]", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private List<String> tags;
}
