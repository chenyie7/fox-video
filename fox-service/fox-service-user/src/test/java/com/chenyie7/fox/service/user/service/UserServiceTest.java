package com.chenyie7.fox.service.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.id.UidGenerator;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCodeEnum;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String DEFAULT_AVATAR_PATH = "/static/avatar/default.png";

    private static final Long GENERATED_UID = 202601010000001L;

    @Mock
    private UserMapper userMapper;

    @Mock
    private UidGenerator uidGenerator;

    private UserService userService;

    @BeforeEach
    void setUp() {
        AvatarProperties avatarProperties = new AvatarProperties();
        avatarProperties.setDefaultPath(DEFAULT_AVATAR_PATH);
        lenient().when(uidGenerator.generate()).thenReturn(GENERATED_UID);
        userService = new UserService(userMapper, avatarProperties, uidGenerator);
    }

    @Test
    void shouldUsePhoneLastFourAsNicknameWhenCreatingDefaultUserWithPhone() {
        User user = userService.createDefaultUser("13800138000");

        assertEquals("用户8000", user.getNickname());
        assertEquals(GENERATED_UID, user.getUid());
        assertEquals(DEFAULT_AVATAR_PATH, user.getAvatarUrl());
        assertEquals(UserStatus.NORMAL, user.getStatus());
        verify(userMapper).insert(user);
    }

    @Test
    void shouldUseFullPhoneAsNicknameWhenPhoneShorterThanFour() {
        User user = userService.createDefaultUser("123");

        assertEquals("用户123", user.getNickname());
    }

    @Test
    void shouldUseProvidedNicknameWhenCreatingDefaultUserWithNickname() {
        User user = userService.createDefaultUser("13800138000", "  小明  ");

        assertEquals("小明", user.getNickname());
        assertEquals(GENERATED_UID, user.getUid());
        assertEquals(UserStatus.NORMAL, user.getStatus());
        verify(userMapper).insert(user);
    }

    @Test
    void shouldUsePhoneSuffixWhenProvidedNicknameIsBlank() {
        User user = userService.createDefaultUser("13800138000", "   ");

        assertEquals("用户8000", user.getNickname());
    }

    @Test
    void shouldDeleteUserWhenDeleteByIdRequested() {
        userService.deleteById(7L);

        verify(userMapper).deleteById(7L);
    }

    @Test
    void shouldReturnUserWhenGetByIdFound() {
        User user = new User();
        when(userMapper.selectById(7L)).thenReturn(user);

        User result = userService.getById(7L);

        assertSame(user, result);
    }

    @Test
    void shouldThrowNotFoundWhenRequireActiveAndUserMissing() {
        when(userMapper.selectById(1L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> userService.requireActive(1L));

        assertEquals(UserErrorCodeEnum.USER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowDisabledWhenRequireActiveAndUserStatusIsNull() {
        User user = new User();
        when(userMapper.selectById(1L)).thenReturn(user);

        BizException ex = assertThrows(BizException.class, () -> userService.requireActive(1L));

        assertEquals(UserErrorCodeEnum.USER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowDisabledWhenRequireActiveAndUserDisabled() {
        User user = new User();
        user.setStatus(UserStatus.DISABLED);
        when(userMapper.selectById(1L)).thenReturn(user);

        BizException ex = assertThrows(BizException.class, () -> userService.requireActive(1L));

        assertEquals(UserErrorCodeEnum.USER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void shouldReturnUserWhenRequireActiveAndUserNormal() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);
        when(userMapper.selectById(1L)).thenReturn(user);

        User result = userService.requireActive(1L);

        assertSame(user, result);
    }

    @Test
    void shouldReturnActiveUserWhenProfileRequested() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);
        when(userMapper.selectById(1L)).thenReturn(user);

        User result = userService.getProfile(1L);

        assertSame(user, result);
    }

    @Test
    void shouldUpdateNicknameAndAvatarWhenBothProvided() {
        User existing = activeUser();
        existing.setNickname("旧昵称");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = updateProfileRequest("新昵称", "/avatar/a.png");

        User updated = userService.updateProfile(1L, req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals("新昵称", captor.getValue().getNickname());
        assertEquals("/avatar/a.png", captor.getValue().getAvatarUrl());
        assertEquals("新昵称", updated.getNickname());
        assertEquals("/avatar/a.png", updated.getAvatarUrl());
    }

    @Test
    void shouldKeepExistingAvatarWhenOnlyNicknameProvided() {
        User existing = activeUser();
        existing.setNickname("旧昵称");
        existing.setAvatarUrl("/avatar/old.png");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = updateProfileRequest("新昵称", null);

        User updated = userService.updateProfile(1L, req);

        assertEquals("新昵称", updated.getNickname());
        assertEquals("/avatar/old.png", updated.getAvatarUrl());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals("新昵称", captor.getValue().getNickname());
        assertNull(captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldKeepExistingNicknameWhenOnlyAvatarProvided() {
        User existing = activeUser();
        existing.setNickname("旧昵称");
        existing.setAvatarUrl("/avatar/old.png");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = updateProfileRequest(null, "/avatar/new.png");

        User updated = userService.updateProfile(1L, req);

        assertEquals("旧昵称", updated.getNickname());
        assertEquals("/avatar/new.png", updated.getAvatarUrl());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertNull(captor.getValue().getNickname());
        assertEquals("/avatar/new.png", captor.getValue().getAvatarUrl());
    }

    @Test
    void shouldReturnExistingUserWithoutUpdateWhenNoProfileFieldProvided() {
        User existing = activeUser();
        existing.setNickname("旧昵称");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = updateProfileRequest(null, null);

        User result = userService.updateProfile(1L, req);

        assertSame(existing, result);
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void shouldRejectDisabledUserWhenUpdatingProfile() {
        User existing = activeUser();
        existing.setStatus(UserStatus.DISABLED);
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = updateProfileRequest("新昵称", null);

        BizException ex = assertThrows(BizException.class, () -> userService.updateProfile(1L, req));

        assertEquals(UserErrorCodeEnum.USER_DISABLED.getCode(), ex.getCode());
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void shouldUpdateOnlyIdAndLastLoginTimeWhenUpdatingLastLoginTime() {
        userService.updateLastLoginTime(9L);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertNotNull(captor.getValue().getLastLoginTime());
        assertNull(captor.getValue().getNickname());
    }

    private User activeUser() {
        User user = new User();
        user.setId(1L);
        user.setStatus(UserStatus.NORMAL);
        return user;
    }

    private UpdateProfileRequest updateProfileRequest(String nickname, String avatarUrl) {
        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname(nickname);
        req.setAvatarUrl(avatarUrl);
        return req;
    }
}
