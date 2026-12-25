package com.chenyie7.fox.service.file.controller;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import cn.dev33.satoken.context.mock.SaTokenContextMockUtil;
import cn.dev33.satoken.interceptor.SaInterceptor;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.framework.security.StpKit;
import com.chenyie7.fox.service.file.service.FileUploadService;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * 未登录访问上传接口应被登录拦截器拒绝。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
class FileUploadControllerAuthenticationTest {

    private static final String FILE_NO = "0123456789abcdef0123456789abcdef";

    private MockMvc mockMvc;

    private FileUploadService fileUploadService;

    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        SaTokenContextMockUtil.setMockContext();
        fileUploadService = mock(FileUploadService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new FileUploadController(fileUploadService, currentUserProvider))
                .addInterceptors(new SaInterceptor(handle -> StpKit.USER.checkLogin()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SaTokenContextMockUtil.clearContext();
    }

    @Test
    void shouldRejectInitWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/file/upload/init").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scene\":\"VIDEO_SOURCE\",\"fileName\":\"a.mp4\",\"size\":10485760,"
                                + "\"contentType\":\"video/mp4\"}"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }

    @Test
    void shouldRejectSignPartsWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/file/upload/sign-parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\",\"partNumbers\":[1]}"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }

    @Test
    void shouldRejectListPartsWhenNotLoggedIn() throws Exception {
        mockMvc.perform(get("/api/file/upload/parts").param("fileNo", FILE_NO))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }

    @Test
    void shouldRejectCompleteWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/file/upload/complete").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO
                                + "\",\"parts\":[{\"partNumber\":1,\"etag\":\"e\"}]}"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }

    @Test
    void shouldRejectAbortWhenNotLoggedIn() throws Exception {
        mockMvc.perform(post("/api/file/upload/abort").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileNo\":\"" + FILE_NO + "\"}"))
                .andExpect(jsonPath("$.code").value("A11000"));

        verifyNoInteractions(fileUploadService, currentUserProvider);
    }
}
