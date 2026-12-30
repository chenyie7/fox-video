package com.chenyie7.fox.service.video.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.video.dto.CategoryCreateRequest;
import com.chenyie7.fox.service.video.dto.CategoryUpdateRequest;
import com.chenyie7.fox.service.video.entity.Category;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import com.chenyie7.fox.service.video.mapper.CategoryMapper;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/**
 * {@link CategoryService} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;

    private CategoryService categoryService;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Category.class);
    }

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryMapper);
    }

    @Test
    void shouldListCategoriesInOrder() {
        Category first = category(1L, "动画", 1);
        Category second = category(2L, "游戏", 2);
        when(categoryMapper.selectList(any())).thenReturn(Arrays.asList(first, second));

        List<CategoryVO> result = categoryService.list();

        assertEquals(2, result.size());
        assertEquals("动画", result.get(0).getName());
        assertEquals(1L, result.get(0).getId());
        assertEquals("游戏", result.get(1).getName());
    }

    @Test
    void shouldReturnEmptyWhenNoCategories() {
        when(categoryMapper.selectList(any())).thenReturn(null);

        assertEquals(Collections.emptyList(), categoryService.list());
    }

    @Test
    void shouldCreateCategoryWithTrimmedNameAndDefaultSortOrder() {
        when(categoryMapper.selectCount(any())).thenReturn(0L);
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("  动画  ");

        CategoryVO result = categoryService.create(request);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).insert(captor.capture());
        assertEquals("动画", captor.getValue().getName());
        assertEquals(0, captor.getValue().getSortOrder());
        assertEquals("动画", result.getName());
    }

    @Test
    void shouldRejectCreateWhenNameAlreadyExists() {
        when(categoryMapper.selectCount(any())).thenReturn(1L);
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("动画");

        BizException ex = assertThrows(BizException.class, () -> categoryService.create(request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE.getCode(), ex.getCode());
        verify(categoryMapper, never()).insert(any(Category.class));
    }

    @Test
    void shouldTranslateDuplicateKeyExceptionOnCreate() {
        when(categoryMapper.selectCount(any())).thenReturn(0L);
        when(categoryMapper.insert(any(Category.class))).thenThrow(new DuplicateKeyException("dup"));
        CategoryCreateRequest request = new CategoryCreateRequest();
        request.setName("动画");

        BizException ex = assertThrows(BizException.class, () -> categoryService.create(request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectInvalidCategoryName() {
        CategoryCreateRequest empty = new CategoryCreateRequest();
        empty.setName("   ");
        CategoryCreateRequest tooLong = new CategoryCreateRequest();
        tooLong.setName("a".repeat(51));

        BizException emptyEx = assertThrows(BizException.class, () -> categoryService.create(empty));
        BizException longEx = assertThrows(BizException.class, () -> categoryService.create(tooLong));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_INVALID.getCode(), emptyEx.getCode());
        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_INVALID.getCode(), longEx.getCode());
        verify(categoryMapper, never()).insert(any(Category.class));
    }

    @Test
    void shouldUpdateCategoryWhenValid() {
        Category existing = category(5L, "旧名", 0);
        when(categoryMapper.selectById(5L)).thenReturn(existing);
        when(categoryMapper.selectCount(any())).thenReturn(0L);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(5L);
        request.setName("  新名 ");
        request.setSortOrder(9);

        CategoryVO result = categoryService.update(request);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).updateById(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getName());
        assertEquals(9, captor.getValue().getSortOrder());
        assertEquals("新名", result.getName());
    }

    @Test
    void shouldRejectUpdateWhenCategoryMissing() {
        when(categoryMapper.selectById(5L)).thenReturn(null);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(5L);
        request.setName("新名");

        BizException ex = assertThrows(BizException.class, () -> categoryService.update(request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verify(categoryMapper, never()).updateById(any(Category.class));
    }

    @Test
    void shouldRejectUpdateWhenNameDuplicated() {
        when(categoryMapper.selectById(5L)).thenReturn(category(5L, "旧名", 0));
        when(categoryMapper.selectCount(any())).thenReturn(1L);
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(5L);
        request.setName("新名");

        BizException ex = assertThrows(BizException.class, () -> categoryService.update(request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE.getCode(), ex.getCode());
        verify(categoryMapper, never()).updateById(any(Category.class));
    }

    @Test
    void shouldTranslateDuplicateKeyExceptionOnUpdate() {
        when(categoryMapper.selectById(5L)).thenReturn(category(5L, "旧名", 0));
        when(categoryMapper.selectCount(any())).thenReturn(0L);
        when(categoryMapper.updateById(any(Category.class))).thenThrow(new DuplicateKeyException("dup"));
        CategoryUpdateRequest request = new CategoryUpdateRequest();
        request.setId(5L);
        request.setName("新名");

        BizException ex = assertThrows(BizException.class, () -> categoryService.update(request));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NAME_DUPLICATE.getCode(), ex.getCode());
    }

    @Test
    void shouldDeleteCategoryWhenExists() {
        when(categoryMapper.selectById(5L)).thenReturn(category(5L, "动画", 0));

        categoryService.delete(5L);

        verify(categoryMapper).deleteById(5L);
    }

    @Test
    void shouldRejectDeleteWhenCategoryMissing() {
        when(categoryMapper.selectById(5L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> categoryService.delete(5L));

        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
        verify(categoryMapper, never()).deleteById(5L);
    }

    @Test
    void shouldQueryDeletedCategoryForHistoricalVideoDisplay() {
        Category deleted = category(5L, "动画", 0);
        deleted.setDeleted(true);
        when(categoryMapper.selectByIdIncludingDeleted(5L)).thenReturn(deleted);

        Category result = categoryService.getByIdIncludingDeleted(5L);

        assertEquals("动画", result.getName());
        assertEquals(null, categoryService.getByIdIncludingDeleted(0L));
    }

    @Test
    void shouldRequireActiveCategory() {
        Category existing = category(5L, "动画", 0);
        when(categoryMapper.selectById(5L)).thenReturn(existing);

        Category result = categoryService.requireActive(5L);

        assertEquals(5L, result.getId());
        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> categoryService.requireActive(0L)).getCode());
        assertEquals(VideoErrorCodeEnum.CATEGORY_NOT_FOUND.getCode(),
                assertThrows(BizException.class, () -> categoryService.requireActive(9L)).getCode());
    }

    @Test
    void shouldBatchResolveCategoryNamesIncludingDeleted() {
        Category deleted = category(5L, "已删除分类", 0);
        deleted.setDeleted(true);
        when(categoryMapper.selectByIdsIncludingDeleted(any())).thenReturn(Collections.singletonList(deleted));

        assertEquals("已删除分类", categoryService.getNameMapIncludingDeleted(Arrays.asList(5L, 0L, 5L)).get(5L));
        assertEquals(0, categoryService.getNameMapIncludingDeleted(Collections.emptyList()).size());
        verify(categoryMapper, org.mockito.Mockito.times(1)).selectByIdsIncludingDeleted(any());
    }

    private Category category(Long id, String name, int sortOrder) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setSortOrder(sortOrder);
        return category;
    }
}
