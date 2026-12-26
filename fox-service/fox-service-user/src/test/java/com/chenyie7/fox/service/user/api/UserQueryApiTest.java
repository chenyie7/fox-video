package com.chenyie7.fox.service.user.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.user.constant.UserStatus;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.mapper.UserMapper;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserQueryApiTest {

    @Mock
    private UserMapper userMapper;

    private UserQueryApiImpl userQueryApi;

    @BeforeEach
    void setUp() {
        AvatarProperties properties = new AvatarProperties();
        properties.setBaseUrl("https://cdn.example.com");
        properties.setDefaultPath("/static/avatar/default.png");
        userQueryApi = new UserQueryApiImpl(userMapper, new AvatarUrlResolver(properties));
    }

    @Test
    void shouldReturnBriefsWithResolvedAvatarAndKeepDisabledUserWhenBatchGetByIds() {
        User normal = user(1L, 9001L, "小明", "/avatar/a.png", UserStatus.NORMAL);
        User disabled = user(2L, 9002L, "封禁用户", "/avatar/b.png", UserStatus.DISABLED);
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(normal, disabled));

        Map<Long, UserBrief> result = userQueryApi.batchGetByIds(Arrays.asList(1L, 2L));

        assertEquals(2, result.size());
        UserBrief first = result.get(1L);
        assertEquals(9001L, first.getUid());
        assertEquals("小明", first.getNickname());
        assertEquals("https://cdn.example.com/avatar/a.png", first.getAvatarUrl());
        UserBrief second = result.get(2L);
        assertEquals(9002L, second.getUid());
        assertEquals("封禁用户", second.getNickname());
        assertEquals("https://cdn.example.com/avatar/b.png", second.getAvatarUrl());
    }

    @Test
    void shouldReturnEmptyMapWhenUserIdsIsNullOrEmpty() {
        assertTrue(userQueryApi.batchGetByIds(null).isEmpty());
        assertTrue(userQueryApi.batchGetByIds(Collections.emptyList()).isEmpty());

        verifyNoInteractions(userMapper);
    }

    @Test
    void shouldReturnEmptyMapWhenAllUserIdsAreNull() {
        Map<Long, UserBrief> result = userQueryApi.batchGetByIds(Arrays.asList(null, null));

        assertTrue(result.isEmpty());
        verifyNoInteractions(userMapper);
    }

    @Test
    void shouldDeduplicateIdsAndOmitMissingUsersWhenBatchGetByIds() {
        when(userMapper.selectBatchIds(any())).thenReturn(List.of(user(1L, 9001L, "小明", "/avatar/a.png",
                UserStatus.NORMAL)));

        Map<Long, UserBrief> result = userQueryApi.batchGetByIds(Arrays.asList(1L, 1L, 2L));

        assertEquals(1, result.size());
        assertTrue(result.containsKey(1L));
        assertFalse(result.containsKey(2L));
        ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(userMapper).selectBatchIds(captor.capture());
        assertEquals(List.of(1L, 2L), List.copyOf(captor.getValue()));
    }

    @Test
    void shouldReturnEmptyMapWhenMapperReturnsNoUsers() {
        when(userMapper.selectBatchIds(any())).thenReturn(Collections.emptyList());

        assertTrue(userQueryApi.batchGetByIds(List.of(1L)).isEmpty());
    }

    @Test
    void shouldReturnEmptyMapWhenMapperReturnsNull() {
        when(userMapper.selectBatchIds(any())).thenReturn(null);

        assertTrue(userQueryApi.batchGetByIds(List.of(1L)).isEmpty());
    }

    @Test
    void shouldSkipNullEntitiesWhenBuildingBriefs() {
        when(userMapper.selectBatchIds(any())).thenReturn(Arrays.asList(null,
                user(3L, 9003L, "小红", "/avatar/c.png", UserStatus.NORMAL)));

        Map<Long, UserBrief> result = userQueryApi.batchGetByIds(List.of(3L));

        assertEquals(1, result.size());
        assertEquals("小红", result.get(3L).getNickname());
    }

    private User user(Long id, Long uid, String nickname, String avatarUrl, int status) {
        User user = new User();
        user.setId(id);
        user.setUid(uid);
        user.setNickname(nickname);
        user.setAvatarUrl(avatarUrl);
        user.setStatus(status);
        return user;
    }
}
