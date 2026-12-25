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

import com.chenyie7.fox.framework.exception.GlobalExceptionHandler;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class UserControllerTest {

    private MockMvc mockMvc;
    private UserService userService;
    private CurrentUserProvider currentUserProvider;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService, currentUserProvider))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnCurrentUserProfileWhenGetMeRequested() throws Exception {
        when(currentUserProvider.getUserId()).thenReturn(1L);
        when(userService.getProfile(1L)).thenReturn(user());

        mockMvc.perform(get("/api/user/me"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").doesNotExist())
                .andExpect(jsonPath("$.data.nickname").value("用户8000"))
                .andExpect(jsonPath("$.data.avatarUrl").value("https://example.com/a.png"));
    }

    @Test
    void shouldReturnPublicProfileWithoutCurrentUserWhenGetOtherUserRequested() throws Exception {
        when(userService.getProfile(2L)).thenReturn(user());

        mockMvc.perform(get("/api/user/2"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.id").doesNotExist())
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
                        .content("{\"nickname\":\"新昵称\",\"avatarUrl\":\"https://example.com/b.png\"}"))
                .andExpect(jsonPath("$.code").value("00000"))
                .andExpect(jsonPath("$.data.nickname").value("新昵称"));

        ArgumentCaptor<UpdateProfileRequest> captor = ArgumentCaptor.forClass(UpdateProfileRequest.class);
        verify(userService).updateProfile(eq(1L), captor.capture());
        assertEquals("新昵称", captor.getValue().getNickname());
        assertEquals("https://example.com/b.png", captor.getValue().getAvatarUrl());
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
    void shouldReturnBadRequestWhenAvatarUrlTooLong() throws Exception {
        String longAvatarUrl = "https://example.com/" + "a".repeat(481);

        mockMvc.perform(post("/api/user/me").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avatarUrl\":\"" + longAvatarUrl + "\"}"))
                .andExpect(jsonPath("$.code").value("A10000"));

        verifyNoInteractions(userService);
    }

    private User user() {
        User user = new User();
        user.setId(1L);
        user.setNickname("用户8000");
        user.setAvatarUrl("https://example.com/a.png");
        return user;
    }
}
