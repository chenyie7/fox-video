package com.chenyie7.fox.service.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.exception.UserErrorCode;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void createDefaultUserUsesPhoneLastFourAsNickname() {
        User user = userService.createDefaultUser("13800138000");
        assertEquals("用户8000", user.getNickname());
        assertEquals(UserStatus.NORMAL, user.getStatus());
        verify(userMapper).insert(user);
    }

    @Test
    void createDefaultUserHandlesShortPhone() {
        User user = userService.createDefaultUser("123");
        assertEquals("用户123", user.getNickname());
    }

    @Test
    void requireActiveThrowsWhenUserNotFound() {
        when(userMapper.selectById(1L)).thenReturn(null);
        BizException ex = assertThrows(BizException.class, () -> userService.requireActive(1L));
        assertEquals(UserErrorCode.USER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void requireActiveThrowsWhenUserDisabled() {
        User user = new User();
        user.setStatus(UserStatus.DISABLED);
        when(userMapper.selectById(1L)).thenReturn(user);
        BizException ex = assertThrows(BizException.class, () -> userService.requireActive(1L));
        assertEquals(UserErrorCode.USER_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void requireActiveReturnsNormalUser() {
        User user = new User();
        user.setStatus(UserStatus.NORMAL);
        when(userMapper.selectById(1L)).thenReturn(user);
        assertSame(user, userService.requireActive(1L));
    }

    @Test
    void deleteByIdDelegatesToMapper() {
        userService.deleteById(7L);
        verify(userMapper).deleteById(7L);
    }

    @Test
    void createDefaultUserUsesProvidedNickname() {
        User user = userService.createDefaultUser("13800138000", "  小明  ");
        assertEquals("小明", user.getNickname());
        assertEquals(UserStatus.NORMAL, user.getStatus());
        verify(userMapper).insert(user);
    }

    @Test
    void updateProfileUpdatesNicknameAndAvatar() {
        User existing = new User();
        existing.setId(1L);
        existing.setStatus(UserStatus.NORMAL);
        existing.setNickname("旧昵称");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("新昵称");
        req.setAvatarUrl("https://example.com/a.png");

        User updated = userService.updateProfile(1L, req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(1L, captor.getValue().getId());
        assertEquals("新昵称", captor.getValue().getNickname());
        assertEquals("https://example.com/a.png", captor.getValue().getAvatarUrl());
        assertEquals("新昵称", updated.getNickname());
        assertEquals("https://example.com/a.png", updated.getAvatarUrl());
    }

    @Test
    void updateProfileKeepsFieldsNotProvided() {
        User existing = new User();
        existing.setId(1L);
        existing.setStatus(UserStatus.NORMAL);
        existing.setNickname("旧昵称");
        existing.setAvatarUrl("https://example.com/old.png");
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("新昵称");

        User updated = userService.updateProfile(1L, req);

        assertEquals("新昵称", updated.getNickname());
        assertEquals("https://example.com/old.png", updated.getAvatarUrl());
    }

    @Test
    void updateProfileRejectsDisabledUser() {
        User existing = new User();
        existing.setId(1L);
        existing.setStatus(UserStatus.DISABLED);
        when(userMapper.selectById(1L)).thenReturn(existing);
        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setNickname("新昵称");

        BizException ex = assertThrows(BizException.class, () -> userService.updateProfile(1L, req));
        assertEquals(UserErrorCode.USER_DISABLED.getCode(), ex.getCode());
        verify(userMapper, org.mockito.Mockito.never()).updateById(org.mockito.ArgumentMatchers.any(User.class));
    }

    @Test
    void getProfileReturnsActiveUser() {
        User existing = new User();
        existing.setId(1L);
        existing.setStatus(UserStatus.NORMAL);
        when(userMapper.selectById(1L)).thenReturn(existing);

        assertSame(existing, userService.getProfile(1L));
    }

    @Test
    void updateLastLoginTimeUpdatesOnlyIdAndTime() {
        userService.updateLastLoginTime(9L);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).updateById(captor.capture());
        assertEquals(9L, captor.getValue().getId());
        assertNotNull(captor.getValue().getLastLoginTime());
    }
}
