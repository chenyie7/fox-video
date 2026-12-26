package com.chenyie7.fox.service.interaction.like.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.interaction.like.entity.Like;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 点赞记录 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface LikeMapper extends BaseMapper<Like> {

    /**
     * 插入点赞记录，已存在未删除记录时忽略（依赖唯一索引保证幂等）。
     *
     * @param like 点赞记录
     * @return 本次实际插入行数：1 插入成功，0 已存在
     */
    int insertIgnoreDuplicate(Like like);

    /**
     * 逻辑删除点赞记录。
     *
     * @return 本次实际删除行数：1 删除成功，0 未点赞
     */
    int logicalDelete(@Param("userId") Long userId,
                      @Param("targetType") Integer targetType,
                      @Param("targetId") Long targetId,
                      @Param("now") LocalDateTime now);

    /**
     * 查询用户在某目标类型下已点赞的全部目标 ID。
     */
    List<Long> selectTargetIdsByUser(@Param("userId") Long userId,
                                     @Param("targetType") Integer targetType);
}
