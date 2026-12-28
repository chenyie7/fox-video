package com.chenyie7.fox.service.video.dto;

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
@Getter
@Setter
@ToString
public class VideoCreateRequest {

    /**
     * 标题，可为空
     */
    @Size(max = 100, message = "标题长度不能超过 100 位")
    private String title;

    /**
     * 简介，可为空
     */
    @Size(max = 2000, message = "简介长度不能超过 2000 位")
    private String intro;

    /**
     * 分类 ID，未选择传 0 或不传
     */
    private Long categoryId;

    /**
     * 封面文件编号（已完成上传）
     */
    private String coverFileNo;

    /**
     * 视频源文件编号（已完成上传）
     */
    private String sourceFileNo;

    /**
     * 标签列表
     */
    private List<String> tags;
}
