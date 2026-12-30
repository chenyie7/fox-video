package com.chenyie7.fox.admin.controller.category;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.admin.support.MockMvcSupport;
import com.chenyie7.fox.service.video.dto.CategoryCreateRequest;
import com.chenyie7.fox.service.video.dto.CategoryIdRequest;
import com.chenyie7.fox.service.video.dto.CategoryUpdateRequest;
import com.chenyie7.fox.service.video.service.CategoryService;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link CategoryController} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
class CategoryControllerTest {

    private CategoryService categoryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        categoryService = mock(CategoryService.class);
        mockMvc = MockMvcSupport.build(new CategoryController(categoryService));
    }

    @Test
    void shouldListCategories() throws Exception {
        CategoryVO vo = new CategoryVO();
        vo.setId(1L);
        vo.setName("动画");
        when(categoryService.list()).thenReturn(List.of(vo));

        mockMvc.perform(get("/admin/category/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").value("1"))
                .andExpect(jsonPath("$.data[0].name").value("动画"));
    }

    @Test
    void shouldCreateCategory() throws Exception {
        CategoryVO vo = new CategoryVO();
        vo.setId(10L);
        vo.setName("动画");
        when(categoryService.create(any(CategoryCreateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/category/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" 动画 \",\"sortOrder\":2}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").value("10"))
                .andExpect(jsonPath("$.data.name").value("动画"));

        ArgumentCaptor<CategoryCreateRequest> captor = ArgumentCaptor.forClass(CategoryCreateRequest.class);
        verify(categoryService).create(captor.capture());
        assertEquals(" 动画 ", captor.getValue().getName());
        assertEquals(2, captor.getValue().getSortOrder());
    }

    @Test
    void shouldReturnBadRequestWhenCreateNameBlank() throws Exception {
        mockMvc.perform(post("/admin/category/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldReturnBadRequestWhenCreateNameTooLong() throws Exception {
        mockMvc.perform(post("/admin/category/create").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + "a".repeat(51) + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldUpdateCategory() throws Exception {
        CategoryVO vo = new CategoryVO();
        vo.setId(5L);
        vo.setName("新名");
        when(categoryService.update(any(CategoryUpdateRequest.class))).thenReturn(vo);

        mockMvc.perform(post("/admin/category/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5,\"name\":\"新名\",\"sortOrder\":3}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.name").value("新名"));

        ArgumentCaptor<CategoryUpdateRequest> captor = ArgumentCaptor.forClass(CategoryUpdateRequest.class);
        verify(categoryService).update(captor.capture());
        assertEquals(5L, captor.getValue().getId());
        assertEquals(3, captor.getValue().getSortOrder());
    }

    @Test
    void shouldReturnBadRequestWhenUpdateIdMissing() throws Exception {
        mockMvc.perform(post("/admin/category/update").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新名\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldDeleteCategory() throws Exception {
        mockMvc.perform(post("/admin/category/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":5}"))
                .andExpect(jsonPath("$.code").value("00000"));

        ArgumentCaptor<CategoryIdRequest> captor = ArgumentCaptor.forClass(CategoryIdRequest.class);
        verify(categoryService).delete(5L);
    }

    @Test
    void shouldReturnBadRequestWhenDeleteIdMissing() throws Exception {
        mockMvc.perform(post("/admin/category/delete").contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(categoryService);
    }
}
