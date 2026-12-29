package com.chenyie7.fox.service.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.service.interaction.entity.FavoriteItem;
import com.chenyie7.fox.service.interaction.model.IdCount;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 收藏明细表 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface FavoriteItemMapper extends BaseMapper<FavoriteItem> {

    /**
     * 插入收藏明细，唯一键冲突时忽略，保证重复收藏幂等。
     */
    int insertIgnore(@Param("id") Long id,
                     @Param("folderId") Long folderId,
                     @Param("userId") Long userId,
                     @Param("targetType") Integer targetType,
                     @Param("targetId") Long targetId);

    /**
     * 统计收藏夹内未删除明细数。
     */
    long countByFolder(@Param("folderId") Long folderId);

    /**
     * 按收藏夹分组统计未删除明细数。
     */
    List<IdCount> countByFolderIds(@Param("folderIds") List<Long> folderIds);

    /**
     * 按目标统计去重收藏用户数。
     */
    long countDistinctUsersByTarget(@Param("targetType") Integer targetType,
                                    @Param("targetId") Long targetId);

    /**
     * 按目标分组统计去重收藏用户数。
     */
    List<IdCount> countDistinctUsersByTargetIds(@Param("targetType") Integer targetType,
                                                @Param("targetIds") List<Long> targetIds);

    /**
     * 查询用户包含指定目标的收藏夹 ID（升序）。
     */
    List<Long> selectFolderIdsByUserAndTarget(@Param("userId") Long userId,
                                              @Param("targetType") Integer targetType,
                                              @Param("targetId") Long targetId);

    /**
     * 查询用户已收藏的目标 ID（去重）。
     */
    List<Long> selectFavoritedTargetIds(@Param("userId") Long userId,
                                        @Param("targetType") Integer targetType,
                                        @Param("targetIds") List<Long> targetIds);

    /**
     * 判断用户是否收藏了目标，返回 1 或 null。
     */
    Integer existsByUserAndTarget(@Param("userId") Long userId,
                                  @Param("targetType") Integer targetType,
                                  @Param("targetId") Long targetId);

    /**
     * 从用户全部收藏夹逻辑删除指定目标。
     */
    int logicalDeleteByUserAndTarget(@Param("userId") Long userId,
                                     @Param("targetType") Integer targetType,
                                     @Param("targetId") Long targetId);

    /**
     * 从指定收藏夹逻辑删除指定目标。
     */
    int logicalDeleteByFolderIdsAndTarget(@Param("userId") Long userId,
                                          @Param("folderIds") List<Long> folderIds,
                                          @Param("targetType") Integer targetType,
                                          @Param("targetId") Long targetId);

    /**
     * 逻辑删除收藏夹内全部明细。
     */
    int logicalDeleteByFolderId(@Param("folderId") Long folderId);

    /**
     * 查询收藏夹内去重后的受影响目标。
     */
    List<FavoriteItem> selectDistinctTargetsByFolderId(@Param("folderId") Long folderId);

    /**
     * 分页查询收藏夹内容，按收藏时间倒序。
     */
    Page<FavoriteItem> selectPageByFolderId(Page<FavoriteItem> page, @Param("folderId") Long folderId);
}
