package com.chenyie7.fox.service.interaction.like.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.interaction.like.entity.LikeCount;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 点赞计数 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface LikeCountMapper extends BaseMapper<LikeCount> {

    /**
     * 查询单个目标的点赞数，无计数行时返回 null。
     */
    Long selectLikeCount(@Param("targetType") Integer targetType,
                         @Param("targetId") Long targetId);

    /**
     * 批量查询目标点赞数，仅返回存在计数行的记录。
     */
    List<LikeCount> selectByTargets(@Param("targetType") Integer targetType,
                                    @Param("targetIds") Collection<Long> targetIds);

    /**
     * 点赞数原子加 1：不存在计数行时插入，存在时在数据库内自增。
     *
     * @param likeCount 待插入计数行（id、targetType、targetId、createTime、updateTime）
     * @return 受影响行数
     */
    int increment(LikeCount likeCount);

    /**
     * 点赞数原子减 1，带 like_count > 0 保护。
     *
     * @return 受影响行数：1 扣减成功，0 计数行不存在或已为 0
     */
    int decrement(@Param("targetType") Integer targetType,
                  @Param("targetId") Long targetId,
                  @Param("now") LocalDateTime now);
}
