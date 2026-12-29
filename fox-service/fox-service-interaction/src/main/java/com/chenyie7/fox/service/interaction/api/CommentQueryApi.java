package com.chenyie7.fox.service.interaction.api;

import java.util.Collection;
import java.util.Map;

/**
 * 评论统计查询接口，供视频模块查询视频评论数。
 */
public interface CommentQueryApi {

    /**
     * 统计视频下未删除的一级评论和回复数量（不含已删除占位）。
     */
    long countByVideoId(Long videoId);

    /**
     * 批量统计视频下未删除的一级评论和回复数量，无数据的视频返回 0。
     */
    Map<Long, Long> countByVideoIds(Collection<Long> videoIds);
}
