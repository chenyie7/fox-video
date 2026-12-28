package com.chenyie7.fox.service.interaction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.interaction.entity.FavoriteFolder;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 收藏夹表 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Mapper
public interface FavoriteFolderMapper extends BaseMapper<FavoriteFolder> {

    /**
     * 查询用户的默认收藏夹。
     */
    FavoriteFolder selectDefaultByUserId(@Param("userId") Long userId);

    /**
     * 锁定并查询用户的默认收藏夹行。
     */
    FavoriteFolder selectDefaultForUpdate(@Param("userId") Long userId);

    /**
     * 锁定并查询收藏夹。
     */
    FavoriteFolder selectByIdForUpdate(@Param("id") Long id);

    /**
     * 按用户和名称查询未删除收藏夹。
     */
    FavoriteFolder selectByUserIdAndName(@Param("userId") Long userId, @Param("name") String name);

    /**
     * 查询用户全部未删除收藏夹，按排序值升序。
     */
    List<FavoriteFolder> selectByUser(@Param("userId") Long userId);

    /**
     * 锁定并查询用户全部未删除收藏夹，按 ID 升序。
     */
    List<FavoriteFolder> selectByUserForUpdate(@Param("userId") Long userId);

    /**
     * 按 ID 升序锁定收藏夹行。
     */
    List<FavoriteFolder> selectByIdsForUpdate(@Param("ids") List<Long> ids);

    /**
     * 查询用户指定可见性的未删除收藏夹，按排序值升序。
     */
    List<FavoriteFolder> selectPublicByUserId(@Param("userId") Long userId,
                                              @Param("visibility") Integer visibility);

    /**
     * 插入默认收藏夹，冲突时忽略（并发创建只保留一条）。
     */
    int insertDefaultFolder(@Param("id") Long id,
                            @Param("userId") Long userId,
                            @Param("name") String name,
                            @Param("description") String description,
                            @Param("visibility") Integer visibility,
                            @Param("sortOrder") Integer sortOrder);
}
