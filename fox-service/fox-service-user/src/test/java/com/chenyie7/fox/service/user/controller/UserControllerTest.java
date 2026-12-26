package com.chenyie7.fox.service.user.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.JacksonConfig;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

class UserControllerTest {

    private MockMvc mockMvc;
    private UserService userService;
    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setBaseUrl("https://cdn.example.com/");
        avatarProperties.setDefaultPath("/static/avatar/default.png");
        JsonMapper.Builder builder = JsonMapper.builder();
        JacksonConfig.configureLongToString(builder);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new UserController(userService, currentUserProvider, new AvatarUrlResolver(avatarProperties)))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(builder))
                .build();
    }

    @Test
    void shouldReturnCurrentUserProfileWhenGetMeRequested() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(1L);
        when(userService.getProfile(1L)).thenReturn(user());

        mockMvc.perform(get("/api/user/me"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("1"))
                .andExpect(jsonPath("$.data.nickname").value("用户8000"))
                .andExpect(jsonPath("$.data.avatarUrl").value("https://cdn.example.com/avatar/a.png"));
    }

    @Test
    void shouldReturnPublicProfileWithoutCurrentUserWhenGetOtherUserRequested() throws Exception {
        when(userService.getProfile(2L)).thenReturn(user());

        mockMvc.perform(get("/api/user/2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").isString())
                .andExpect(jsonPath("$.data.id").value("1"))
                .andExpect(jsonPath("$.data.nickname").value("用户8000"));

        verifyNoInteractions(currentUserProvider);
    }

    @Test
    void shouldUpdateProfileAndReturnItWhenUpdateMeRequested() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(1L);
        User updated = user();
        updated.setNickname("新昵称");
        when(userService.updateProfile(eq(1L), any(UpdateProfileRequest.class))).thenReturn(updated);

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"新昵称\",\"avatarUrl\":\"/avatar/b.png\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.nickname").value("新昵称"));

        ArgumentCaptor<UpdateProfileRequest> captor = ArgumentCaptor.forClass(UpdateProfileRequest.class);
        verify(userService).updateProfile(eq(1L), captor.capture());
        assertEquals("新昵称", captor.getValue().getNickname());
        assertEquals("/avatar/b.png", captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldReturnBadRequestWhenNicknameBlank() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"   \"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenNicknameTooLong() throws Exception {
        String longName = "a".repeat(51);

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"" + longName + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlIsNotRelativePath() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"https://example.com/b.png\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlTooLong() throws Exception {
        String longAvatarUrl = "/avatar/" + "a".repeat(493);

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"" + longAvatarUrl + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlIsProtocolRelative() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"//evil.com/a.png\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlContainsParentSegment() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/../evil.png\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlContainsBackslash() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/..\\\\..\\\\etc\\\\passwd\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlUsesEncodedParentSegment() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/%2e%2e/x\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldReturnBadRequestWhenAvatarUrlEndsWithParentSegment() throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/avatar/..\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldAcceptUppercaseRelativeAvatarPath() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(1L);
        when(userService.updateProfile(eq(1L), any(UpdateProfileRequest.class))).thenReturn(user());

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/AVATAR/2026/12/a.jpg\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(userService).updateProfile(eq(1L), any(UpdateProfileRequest.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/a.png?x=1",
            "/a%20b.png",
            "/头像.png",
            "/a b.png",
            "/a//b.png"
    })
    void shouldReturnBadRequestWhenAvatarUrlViolatesPathWhitelist(String avatarUrl) throws Exception {
        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"" + avatarUrl + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldAcceptRelativeAvatarUrlWithoutParentSegment() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(1L);
        when(userService.updateProfile(eq(1L), any(UpdateProfileRequest.class))).thenReturn(user());

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"/avatar/..hidden.png\"}"))
                .andExpect(jsonPath("$.code").value("00000"));

        verify(userService).updateProfile(eq(1L), any(UpdateProfileRequest.class));
    }

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setNickname("用户8000");
        user.setAvatarUrl("/avatar/a.png");
        return user;
    }
}
