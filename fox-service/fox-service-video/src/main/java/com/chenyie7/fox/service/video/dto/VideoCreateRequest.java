package com.chenyie7.fox.service.video.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建视频草稿请求。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "创建视频草稿请求")
@Getter
@Setter
@ToString
public class VideoCreateRequest {

    /**
     * 标题，可为空
     */
    @Size(max = 100)
    @Schema(description = "视频标题，可为空，最长 100 字", example = "我的第一支视频", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String title;

    /**
     * 简介，可为空
     */
    @Size(max = 2000)
    @Schema(description = "视频简介，可为空，最长 2000 字", example = "记录生活点滴", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String intro;

    /**
     * 分类 ID，未选择传 0 或不传
     */
    @Schema(description = "分类 ID，未选择传 0 或不传；传非 0 值时须为未删除分类",
            example = "10001", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Long categoryId;

    /**
     * 封面文件编号（已完成上传）
     */
    @Schema(description = "封面文件编号（已完成上传，场景 VIDEO_COVER），不传表示暂无封面",
            example = "6f1e2d3c4b5a69788796a5b4c3d2e1f0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String coverFileNo;

    /**
     * 视频源文件编号（已完成上传）
     */
    @Schema(description = "视频源文件编号（已完成上传，场景 VIDEO_SOURCE），不传表示暂无视频源",
            example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String sourceFileNo;

    /**
     * 标签列表
     */
    @Schema(description = "标签列表，可选；每个标签去首尾空白后不可为空且不可含控制字符，自动去重，空白元素忽略；"
            + "单个长度与数量上限由系统配置 video.tag.max-length（默认 20 字）、video.tag.max-count（默认 5 个）控制",
            example = "[\"旅行\",\"美食\"]", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private List<String> tags;
}
