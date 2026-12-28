package com.chenyie7.fox.service.video.dto;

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
@Getter
@Setter
@ToString
public class VideoUpdateRequest {

    /**
     * 稿件 ID
     */
    @NotNull(message = "稿件ID不能为空")
    private Long videoId;

    /**
     * 标题最终值
     */
    @Size(max = 100, message = "标题长度不能超过 100 位")
    private String title;

    /**
     * 简介最终值
     */
    @Size(max = 2000, message = "简介长度不能超过 2000 位")
    private String intro;

    /**
     * 分类 ID 最终值，未选择传 0 或 null
     */
    private Long categoryId;

    /**
     * 新封面文件编号，不传表示不变
     */
    private String coverFileNo;

    /**
     * 新视频源文件编号，不传表示不变
     */
    private String sourceFileNo;

    /**
     * 标签全量替换列表，不传（null）表示不变，空列表表示清空
     */
    private List<String> tags;
}
