package com.chenyie7.fox.service.interaction.api;

/**
 * 评论目标（视频）解析 SPI，由视频模块实现。
 */
public interface CommentTargetResolver {

    /**
     * 视频存在且可评论（已过审、未下架/删除）时返回视频作者 ID，否则返回 null。
     */
    Long resolveCommentableOwnerId(Long videoId);

    /**
     * 仅查询视频作者 ID（删除权限判断用，视频已下架也应能查到），不存在返回 null。
     */
    Long findOwnerId(Long videoId);
}
