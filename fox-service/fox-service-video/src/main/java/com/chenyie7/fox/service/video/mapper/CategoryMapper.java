package com.chenyie7.fox.service.video.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chenyie7.fox.service.video.entity.Category;
import java.util.Collection;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 视频分类表 Mapper。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 按 ID 查询分类，包含已逻辑删除的记录（用于历史视频展示分类名）。
     *
     * @param id 分类 ID
     * @return 分类，不存在时返回 null
     */
    Category selectByIdIncludingDeleted(@Param("id") Long id);

    /**
     * 批量按 ID 查询分类，包含已逻辑删除的记录。
     *
     * @param ids 分类 ID 集合
     * @return 分类列表
     */
    List<Category> selectByIdsIncludingDeleted(@Param("ids") Collection<Long> ids);
}
