package com.chenyie7.fox.service.video.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.video.constant.VideoConstants;
import com.chenyie7.fox.service.video.dto.CategoryCreateRequest;
import com.chenyie7.fox.service.video.dto.CategoryUpdateRequest;
import com.chenyie7.fox.service.video.entity.Category;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import com.chenyie7.fox.service.video.mapper.CategoryMapper;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 视频分类服务：未删除分类查询、创建、更新与逻辑删除。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final int MAX_NAME_LENGTH = 50;

    private static final int DEFAULT_SORT_ORDER = 0;

    private final CategoryMapper categoryMapper;

    /**
     * 查询全部未删除分类，按排序值升序、ID 升序。
     */
    public List<CategoryVO> list() {
        List<Category> categories = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .orderByAsc(Category::getSortOrder)
                .orderByAsc(Category::getId));
        List<CategoryVO> result = new ArrayList<>(categories == null ? 0 : categories.size());
        if (categories != null) {
            for (Category category : categories) {
                if (category != null) {
                    result.add(CategoryVO.from(category));
                }
            }
        }
        return result;
    }

    /**
     * 创建分类。未删除分类名称唯一，并发重复由唯一索引兜底。
     */
    public CategoryVO create(CategoryCreateRequest request) {
        String name = normalizeName(request == null ? null : request.getName());
        Integer sortOrder = request == null || request.getSortOrder() == null
                ? DEFAULT_SORT_ORDER : request.getSortOrder();
        Long count = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getName, name));
        if (count != null && count > 0) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE);
        }
        Category category = new Category();
        category.setName(name);
        category.setSortOrder(sortOrder);
        try {
            categoryMapper.insert(category);
        } catch (DuplicateKeyException ex) {
            log.warn("创建分类触发名称唯一约束冲突, name={}", name, ex);
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE);
        }
        return CategoryVO.from(category);
    }

    /**
     * 更新分类名称与排序值。未删除分类名称唯一，并发重复由唯一索引兜底。
     */
    public CategoryVO update(CategoryUpdateRequest request) {
        if (request == null || request.getId() == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        Category existing = categoryMapper.selectById(request.getId());
        if (existing == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        String name = normalizeName(request.getName());
        Integer sortOrder = request.getSortOrder() == null
                ? DEFAULT_SORT_ORDER : request.getSortOrder();
        Long count = categoryMapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getName, name)
                .ne(Category::getId, request.getId()));
        if (count != null && count > 0) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE);
        }
        Category update = new Category();
        update.setId(existing.getId());
        update.setName(name);
        update.setSortOrder(sortOrder);
        try {
            categoryMapper.updateById(update);
        } catch (DuplicateKeyException ex) {
            log.warn("更新分类触发名称唯一约束冲突, id={}, name={}", existing.getId(), name, ex);
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE);
        }
        existing.setName(name);
        existing.setSortOrder(sortOrder);
        return CategoryVO.from(existing);
    }

    /**
     * 逻辑删除分类。不影响已有视频引用。
     */
    public void delete(Long id) {
        if (id == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        Category existing = categoryMapper.selectById(id);
        if (existing == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        categoryMapper.deleteById(id);
    }

    /**
     * 查询未删除分类，不存在或已删除时抛出分类不存在。
     */
    public Category requireActive(Long id) {
        if (id == null || id == VideoConstants.NO_CATEGORY_ID) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    /**
     * 按 ID 查询任意状态分类（含已删除），不存在返回 null。
     */
    public Category getByIdIncludingDeleted(Long id) {
        if (id == null || id == VideoConstants.NO_CATEGORY_ID) {
            return null;
        }
        return categoryMapper.selectByIdIncludingDeleted(id);
    }

    /**
     * 批量查询分类名称（含已删除），用于历史视频展示。
     */
    public Map<Long, String> getNameMapIncludingDeleted(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        LinkedHashSet<Long> distinctIds = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null && id != VideoConstants.NO_CATEGORY_ID) {
                distinctIds.add(id);
            }
        }
        if (distinctIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Category> categories = categoryMapper.selectByIdsIncludingDeleted(distinctIds);
        if (categories == null || categories.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>(categories.size() * 2);
        for (Category category : categories) {
            if (category != null && category.getId() != null) {
                result.put(category.getId(), category.getName() == null ? "" : category.getName());
            }
        }
        return result;
    }

    private String normalizeName(String name) {
        if (name == null) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_INVALID);
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_NAME_LENGTH) {
            throw new BizException(VideoErrorCodeEnum.CATEGORY_NAME_INVALID);
        }
        return trimmed;
    }
}
