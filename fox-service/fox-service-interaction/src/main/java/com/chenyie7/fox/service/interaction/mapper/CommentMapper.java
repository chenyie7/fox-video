package com.chenyie7.fox.service.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.service.interaction.entity.Comment;
import com.chenyie7.fox.service.interaction.model.VideoCommentCount;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 评论表 Mapper，所有 SQL 定义在 CommentMapper.xml。
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 按 ID 查询评论（包含已逻辑删除的评论）。
     */
    Comment selectByIdIncludingDeleted(@Param("id") Long id);

    /**
     * 查询未删除的一级评论。
     */
    Comment selectLiveRootById(@Param("id") Long id);

    /**
     * 锁定一级评论行（包含已删除），用于事务并发控制。
     */
    Comment selectRootForUpdate(@Param("id") Long id);

    /**
     * 锁定二级回复行（包含已删除），用于事务并发控制。
     */
    Comment selectReplyForUpdate(@Param("id") Long id);

    /**
     * 逻辑删除一级评论及该楼全部回复。
     */
    int deleteRootWithReplies(@Param("rootId") Long rootId);

    /**
     * 逻辑删除单条二级回复。
     */
    int deleteReply(@Param("replyId") Long replyId);

    /**
     * 一级评论回复数加一。
     */
    int incrementRootReplyCount(@Param("rootId") Long rootId);

    /**
     * 一级评论回复数减一（带 reply_count > 0 保护）。
     */
    int decrementRootReplyCount(@Param("rootId") Long rootId);

    /**
     * 分页查询视频下一级评论，按创建时间倒序。
     */
    Page<Comment> selectRootPage(Page<Comment> page, @Param("videoId") Long videoId);

    /**
     * 分页查询某楼可见回复（含已删除占位），按创建时间正序。
     */
    Page<Comment> selectReplyPage(Page<Comment> page, @Param("rootId") Long rootId);

    /**
     * 批量查询各楼可见回复的前 limit 条，按 root_id、创建时间正序。
     */
    List<Comment> selectPreviewReplies(@Param("rootIds") Collection<Long> rootIds, @Param("limit") int limit);

    /**
     * 统计视频下未删除评论数（一级评论 + 回复，不含已删除占位）。
     */
    long countByVideoId(@Param("videoId") Long videoId);

    /**
     * 按视频分组统计未删除评论数。
     */
    List<VideoCommentCount> countGroupByVideoIds(@Param("videoIds") Collection<Long> videoIds);
}
