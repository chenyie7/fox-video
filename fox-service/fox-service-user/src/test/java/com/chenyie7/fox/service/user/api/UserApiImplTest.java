package com.chenyie7.fox.service.user.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link UserApiImpl} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@ExtendWith(MockitoExtension.class)
class UserApiImplTest {

    @Mock
    private UserMapper userMapper;

    private UserApiImpl userApi;

    @BeforeEach
    void setUp() {
        userApi = new UserApiImpl(userMapper);
    }

    @Test
    void shouldReturnEmptyListWhenInputIsEmpty() {
        assertTrue(userApi.getUserBriefList(Collections.emptyList()).isEmpty());
        assertTrue(userApi.getUserBriefList(null).isEmpty());
        verifyNoInteractions(userMapper);
    }

    @Test
    void shouldDeduplicateIdsSkipMissingAndKeepInputOrder() {
        User userA = user(1L, "用户A", "/avatar/a.png");
        User userC = user(3L, "用户C", "/avatar/c.png");
        when(userMapper.selectBatchIds(anyCollection())).thenReturn(Arrays.asList(userC, userA));

        List<UserBriefVO> result = userApi.getUserBriefList(Arrays.asList(1L, 2L, 1L, 3L));

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getUserId());
        assertEquals("用户A", result.get(0).getNickname());
        assertEquals("/avatar/a.png", result.get(0).getAvatarUrl());
        assertEquals(3L, result.get(1).getUserId());
    }

    @Test
    void shouldReturnEmptyListWhenNoUsersFound() {
        when(userMapper.selectBatchIds(anyCollection())).thenReturn(Collections.singletonList(null));

        List<UserBriefVO> result = userApi.getUserBriefList(Collections.singletonList(9L));

        assertTrue(result.isEmpty());
    }

    private User user(Long id, String nickname, String avatarUrl) {
        User user = new User();
        user.setId(id);
        user.setNickname(nickname);
        user.setAvatarUrl(avatarUrl);
        return user;
    }
}
