package com.chenyie7.fox.service.video.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.video.service.CategoryService;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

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
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(new CategoryController(categoryService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @Test
    void shouldReturnCategoryList() throws Exception {
        CategoryVO vo = new CategoryVO();
        vo.setId(1L);
        vo.setName("动画");
        when(categoryService.list()).thenReturn(List.of(vo));

        mockMvc.perform(get("/api/category/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data[0].id").isString())
                .andExpect(jsonPath("$.data[0].id").value("1"))
                .andExpect(jsonPath("$.data[0].name").value("动画"));
    }

    @Test
    void shouldReturnEmptyListWhenNoCategories() throws Exception {
        when(categoryService.list()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/category/list"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data").isEmpty());
    }
}
