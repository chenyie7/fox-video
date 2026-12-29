package com.chenyie7.fox.service.interaction.like.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.interaction.like.cache.LikeCache;
import com.chenyie7.fox.service.interaction.like.constant.LikeTargetType;
import com.chenyie7.fox.service.interaction.like.entity.Like;
import com.chenyie7.fox.service.interaction.like.entity.LikeCount;
import com.chenyie7.fox.service.interaction.like.exception.LikeErrorCode;
import com.chenyie7.fox.service.interaction.like.mapper.LikeCountMapper;
import com.chenyie7.fox.service.interaction.like.mapper.LikeMapper;
import com.chenyie7.fox.service.interaction.like.spi.LikeTargetValidator;
import com.chenyie7.fox.service.interaction.like.spi.LikeTargetValidatorRegistry;
import com.chenyie7.fox.service.interaction.like.vo.LikeStatusVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link LikeServiceImpl} 单元测试。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class LikeServiceImplTest {

    private static final Long USER_ID = 7L;
    private static final Long TARGET_ID = 123L;
    private static final String VIDEO = "VIDEO";

    @Mock
    private LikeMapper likeMapper;

    @Mock
    private LikeCountMapper likeCountMapper;

    @Mock
    private LikeCache likeCache;

    @Mock
    private SnowflakeId snowflakeId;

    private LikeServiceImpl likeService;

    @BeforeEach
    void setUp() {
        likeService = createService(new FakeValidator(true));
    }

    @Test
    void shouldInsertLikeAndIncrementCountWhenFirstLike() {
        when(snowflakeId.generate()).thenReturn(100L, 200L);
        when(likeMapper.insertIgnoreDuplicate(any(Like.class))).thenReturn(1);
        when(likeCountMapper.increment(any(LikeCount.class))).thenReturn(1);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(5L);

        LikeStatusVO result = likeService.like(USER_ID, VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(5L, result.getLikeCount());
        ArgumentCaptor<Like> likeCaptor = ArgumentCaptor.forClass(Like.class);
        verify(likeMapper).insertIgnoreDuplicate(likeCaptor.capture());
        Like savedLike = likeCaptor.getValue();
        assertEquals(100L, savedLike.getId());
        assertEquals(USER_ID, savedLike.getUserId());
        assertEquals(1, savedLike.getTargetType());
        assertEquals(TARGET_ID, savedLike.getTargetId());
        assertNotNull(savedLike.getCreateTime());
        assertNotNull(savedLike.getUpdateTime());
        ArgumentCaptor<LikeCount> countCaptor = ArgumentCaptor.forClass(LikeCount.class);
        verify(likeCountMapper).increment(countCaptor.capture());
        LikeCount savedCount = countCaptor.getValue();
        assertEquals(200L, savedCount.getId());
        assertEquals(1, savedCount.getTargetType());
        assertEquals(TARGET_ID, savedCount.getTargetId());
        assertNotNull(savedCount.getCreateTime());
        assertNotNull(savedCount.getUpdateTime());
        verify(likeCache).incrementCountIfPresent(LikeTargetType.VIDEO, TARGET_ID, 1L);
        verify(likeCache).addLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID);
    }

    @Test
    void shouldNotIncrementWhenLikeAlreadyExists() {
        when(snowflakeId.generate()).thenReturn(100L);
        when(likeMapper.insertIgnoreDuplicate(any(Like.class))).thenReturn(0);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(3L);

        LikeStatusVO result = likeService.like(USER_ID, VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(3L, result.getLikeCount());
        verify(likeCountMapper, never()).increment(any(LikeCount.class));
        verify(likeCache, never()).incrementCountIfPresent(any(), any(), anyLong());
        verify(likeCache).addLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID);
    }

    @Test
    void shouldReturnZeroCountWhenCountRowMissingAfterLike() {
        when(snowflakeId.generate()).thenReturn(100L);
        when(likeMapper.insertIgnoreDuplicate(any(Like.class))).thenReturn(0);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(null);

        LikeStatusVO result = likeService.like(USER_ID, VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(0L, result.getLikeCount());
    }

    @Test
    void shouldNormalizeTargetTypeNameWhenLiking() {
        when(snowflakeId.generate()).thenReturn(100L);
        when(likeMapper.insertIgnoreDuplicate(any(Like.class))).thenReturn(0);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(0L);

        LikeStatusVO result = likeService.like(USER_ID, " video ", TARGET_ID);

        assertTrue(result.isLiked());
        verify(likeCache).addLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "COMMENT", "UNKNOWN"})
    void shouldRejectUnsupportedTargetTypeWhenLiking(String targetType) {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.like(USER_ID, targetType, TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache, snowflakeId);
    }

    @Test
    void shouldRejectLikeWhenNoValidatorRegisteredForTargetType() {
        LikeServiceImpl serviceWithoutValidator = createService(null);

        BizException ex = assertThrows(BizException.class,
                () -> serviceWithoutValidator.like(USER_ID, VIDEO, TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache, snowflakeId);
    }

    @Test
    void shouldRejectLikeWhenTargetNotLikeable() {
        LikeServiceImpl service = createService(new FakeValidator(false));

        BizException ex = assertThrows(BizException.class,
                () -> service.like(USER_ID, VIDEO, TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_NOT_LIKEABLE.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache, snowflakeId);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidTargetIdWhenLiking(Long targetId) {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.like(USER_ID, VIDEO, targetId));

        assertEquals(LikeErrorCode.TARGET_ID_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache, snowflakeId);
    }

    @Test
    void shouldRejectLikeWhenUserIdNull() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.like(null, VIDEO, TARGET_ID));

        assertEquals(CommonErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache, snowflakeId);
    }

    @Test
    void shouldDeleteLikeAndDecrementCountWhenUnlikingExistingLike() {
        LikeServiceImpl serviceWithoutValidator = createService(null);
        when(likeMapper.logicalDelete(eq(USER_ID), eq(1), eq(TARGET_ID), any(LocalDateTime.class))).thenReturn(1);
        when(likeCountMapper.decrement(eq(1), eq(TARGET_ID), any(LocalDateTime.class))).thenReturn(1);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(2L);

        LikeStatusVO result = serviceWithoutValidator.unlike(USER_ID, VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(2L, result.getLikeCount());
        verify(likeCountMapper).decrement(eq(1), eq(TARGET_ID), any(LocalDateTime.class));
        verify(likeCache).removeLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID);
        verify(likeCache).incrementCountIfPresent(LikeTargetType.VIDEO, TARGET_ID, -1L);
    }

    @Test
    void shouldNotDecrementWhenUnlikeWithoutExistingLike() {
        when(likeMapper.logicalDelete(eq(USER_ID), eq(1), eq(TARGET_ID), any(LocalDateTime.class))).thenReturn(0);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(null);

        LikeStatusVO result = likeService.unlike(USER_ID, VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(0L, result.getLikeCount());
        verify(likeCountMapper, never()).decrement(any(), any(), any());
        verify(likeCache).removeLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID);
        verify(likeCache, never()).incrementCountIfPresent(any(), any(), anyLong());
    }

    @Test
    void shouldRejectUnsupportedTargetTypeWhenUnliking() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.unlike(USER_ID, "UNKNOWN", TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache);
    }

    @Test
    void shouldRejectInvalidTargetIdWhenUnliking() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.unlike(USER_ID, VIDEO, 0L));

        assertEquals(LikeErrorCode.TARGET_ID_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache);
    }

    @Test
    void shouldRejectUnlikeWhenUserIdNull() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.unlike(null, VIDEO, TARGET_ID));

        assertEquals(CommonErrorCode.UNAUTHORIZED.getCode(), ex.getCode());
        verifyNoInteractions(likeMapper, likeCountMapper, likeCache);
    }

    @Test
    void shouldReturnCachedLikedStateAndCountWhenStatusCacheHit() {
        when(likeCache.findLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID)).thenReturn(Boolean.TRUE);
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(7L);

        LikeStatusVO result = likeService.status(USER_ID, VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(7L, result.getLikeCount());
        verifyNoInteractions(likeMapper, likeCountMapper);
    }

    @Test
    void shouldReturnCachedNotLikedStateWhenStatusCacheHit() {
        when(likeCache.findLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID)).thenReturn(Boolean.FALSE);
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(0L);

        LikeStatusVO result = likeService.status(USER_ID, VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(0L, result.getLikeCount());
        verifyNoInteractions(likeMapper, likeCountMapper);
    }

    @Test
    void shouldReturnNotLikedForAnonymousStatusWithoutTouchingLikedCache() {
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(4L);

        LikeStatusVO result = likeService.status(null, VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(4L, result.getLikeCount());
        verify(likeCache, never()).findLiked(any(), any(), any());
        verify(likeCache, never()).putLiked(any(), any(), any());
        verifyNoInteractions(likeMapper, likeCountMapper);
    }

    @Test
    void shouldBackfillLikedSetAndCountWhenStatusCacheMiss() {
        when(likeCache.findLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeMapper.selectTargetIdsByUser(USER_ID, 1)).thenReturn(List.of(TARGET_ID, 456L));
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(3L);

        LikeStatusVO result = likeService.status(USER_ID, VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(3L, result.getLikeCount());
        verify(likeCache).putLiked(USER_ID, LikeTargetType.VIDEO, Set.of(TARGET_ID, 456L));
        verify(likeCache).putCount(LikeTargetType.VIDEO, TARGET_ID, 3L);
    }

    @Test
    void shouldReturnDefaultEmptyLikedSetAndZeroCountWhenDatabaseHasNoData() {
        when(likeCache.findLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeMapper.selectTargetIdsByUser(USER_ID, 1)).thenReturn(null);
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeCountMapper.selectLikeCount(1, TARGET_ID)).thenReturn(null);

        LikeStatusVO result = likeService.status(USER_ID, VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(0L, result.getLikeCount());
        verify(likeCache).putLiked(USER_ID, LikeTargetType.VIDEO, Collections.emptySet());
        verify(likeCache).putCount(LikeTargetType.VIDEO, TARGET_ID, 0L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "UNKNOWN"})
    void shouldRejectUnsupportedTargetTypeWhenQueryingStatus(String targetType) {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.status(USER_ID, targetType, TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(likeCache, likeMapper, likeCountMapper);
    }

    @Test
    void shouldRejectInvalidTargetIdWhenQueryingStatus() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.status(USER_ID, VIDEO, null));

        assertEquals(LikeErrorCode.TARGET_ID_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(likeCache, likeMapper, likeCountMapper);
    }

    @Test
    void shouldQuerySingleTargetViaLikeQueryApi() {
        when(likeCache.findLiked(USER_ID, LikeTargetType.VIDEO, TARGET_ID)).thenReturn(Boolean.TRUE);
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(2L);

        LikeStatusVO result = likeService.query(USER_ID, LikeTargetType.VIDEO, TARGET_ID);

        assertTrue(result.isLiked());
        assertEquals(2L, result.getLikeCount());
    }

    @Test
    void shouldReturnNotLikedForAnonymousQuery() {
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(0L);

        LikeStatusVO result = likeService.query(null, LikeTargetType.VIDEO, TARGET_ID);

        assertFalse(result.isLiked());
        assertEquals(0L, result.getLikeCount());
        verify(likeCache, never()).findLiked(any(), any(), any());
    }

    @Test
    void shouldRejectNullTargetTypeInQuery() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.query(USER_ID, null, TARGET_ID));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectInvalidTargetIdInQuery() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.query(USER_ID, LikeTargetType.VIDEO, 0L));

        assertEquals(LikeErrorCode.TARGET_ID_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldReturnEmptyMapWhenBatchQueryTargetIdsNullOrEmpty() {
        assertTrue(likeService.batchQuery(USER_ID, LikeTargetType.VIDEO, null).isEmpty());
        assertTrue(likeService.batchQuery(USER_ID, LikeTargetType.VIDEO, Collections.emptyList()).isEmpty());
        verifyNoInteractions(likeCache, likeMapper, likeCountMapper);
    }

    @Test
    void shouldRejectNullTargetTypeInBatchQuery() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.batchQuery(USER_ID, null, List.of(TARGET_ID)));

        assertEquals(LikeErrorCode.TARGET_TYPE_NOT_SUPPORTED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectInvalidTargetIdInBatchQuery() {
        BizException ex = assertThrows(BizException.class,
                () -> likeService.batchQuery(USER_ID, LikeTargetType.VIDEO, List.of(TARGET_ID, 0L)));

        assertEquals(LikeErrorCode.TARGET_ID_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(likeCache, likeMapper, likeCountMapper);
    }

    @Test
    void shouldBatchQueryWithLikedCacheHitAndBackfillMissingCounts() {
        List<Long> distinctIds = List.of(TARGET_ID, 456L);
        Map<Long, Boolean> likedMap = new LinkedHashMap<>();
        likedMap.put(TARGET_ID, Boolean.TRUE);
        likedMap.put(456L, Boolean.FALSE);
        when(likeCache.findLikedBatch(USER_ID, LikeTargetType.VIDEO, distinctIds))
                .thenReturn(Optional.of(likedMap));
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(5L);
        when(likeCache.getCount(LikeTargetType.VIDEO, 456L)).thenReturn(null);
        when(likeCountMapper.selectByTargets(1, List.of(456L))).thenReturn(List.of(countRow(456L, 8L)));

        Map<Long, LikeStatusVO> result = likeService.batchQuery(USER_ID, LikeTargetType.VIDEO,
                List.of(TARGET_ID, 456L, TARGET_ID));

        assertEquals(List.of(TARGET_ID, 456L), new ArrayList<>(result.keySet()));
        assertTrue(result.get(TARGET_ID).isLiked());
        assertEquals(5L, result.get(TARGET_ID).getLikeCount());
        assertFalse(result.get(456L).isLiked());
        assertEquals(8L, result.get(456L).getLikeCount());
        verify(likeCache).putCount(LikeTargetType.VIDEO, 456L, 8L);
        verify(likeCache, never()).putCount(eq(LikeTargetType.VIDEO), eq(TARGET_ID), anyLong());
        verify(likeMapper, never()).selectTargetIdsByUser(any(), any());
        verify(likeCache, never()).putLiked(any(), any(), any());
    }

    @Test
    void shouldBatchQueryLoadLikedSetFromDatabaseWhenCacheMisses() {
        List<Long> ids = List.of(TARGET_ID, 456L);
        when(likeCache.findLikedBatch(USER_ID, LikeTargetType.VIDEO, ids)).thenReturn(Optional.empty());
        when(likeMapper.selectTargetIdsByUser(USER_ID, 1)).thenReturn(List.of(TARGET_ID));
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(0L);
        when(likeCache.getCount(LikeTargetType.VIDEO, 456L)).thenReturn(2L);

        Map<Long, LikeStatusVO> result = likeService.batchQuery(USER_ID, LikeTargetType.VIDEO, ids);

        assertTrue(result.get(TARGET_ID).isLiked());
        assertEquals(0L, result.get(TARGET_ID).getLikeCount());
        assertFalse(result.get(456L).isLiked());
        assertEquals(2L, result.get(456L).getLikeCount());
        verify(likeCache).putLiked(USER_ID, LikeTargetType.VIDEO, Set.of(TARGET_ID));
        verify(likeCountMapper, never()).selectByTargets(any(), any());
    }

    @Test
    void shouldBatchQueryReturnNotLikedForAnonymousWithoutLikedCache() {
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeCache.getCount(LikeTargetType.VIDEO, 456L)).thenReturn(4L);
        when(likeCountMapper.selectByTargets(1, List.of(TARGET_ID))).thenReturn(null);

        Map<Long, LikeStatusVO> result = likeService.batchQuery(null, LikeTargetType.VIDEO,
                List.of(TARGET_ID, 456L));

        assertFalse(result.get(TARGET_ID).isLiked());
        assertEquals(0L, result.get(TARGET_ID).getLikeCount());
        assertFalse(result.get(456L).isLiked());
        assertEquals(4L, result.get(456L).getLikeCount());
        verify(likeCache).putCount(LikeTargetType.VIDEO, TARGET_ID, 0L);
        verify(likeCache, never()).findLikedBatch(any(), any(), any());
        verify(likeCache, never()).putLiked(any(), any(), any());
        verify(likeMapper, never()).selectTargetIdsByUser(any(), any());
    }

    @Test
    void shouldBatchQueryNormalizeInvalidRowsAndMissingCountsToZero() {
        List<Long> ids = List.of(TARGET_ID, 456L, 789L);
        Map<Long, Boolean> likedMap = new LinkedHashMap<>();
        likedMap.put(TARGET_ID, Boolean.FALSE);
        likedMap.put(456L, Boolean.FALSE);
        likedMap.put(789L, Boolean.FALSE);
        when(likeCache.findLikedBatch(USER_ID, LikeTargetType.VIDEO, ids))
                .thenReturn(Optional.of(likedMap));
        when(likeCache.getCount(LikeTargetType.VIDEO, TARGET_ID)).thenReturn(null);
        when(likeCache.getCount(LikeTargetType.VIDEO, 456L)).thenReturn(null);
        when(likeCache.getCount(LikeTargetType.VIDEO, 789L)).thenReturn(null);
        LikeCount nullCountRow = countRow(TARGET_ID, null);
        LikeCount negativeCountRow = countRow(456L, -2L);
        LikeCount nullTargetRow = countRow(null, 9L);
        when(likeCountMapper.selectByTargets(1, ids))
                .thenReturn(Arrays.asList(null, nullCountRow, negativeCountRow, nullTargetRow));

        Map<Long, LikeStatusVO> result = likeService.batchQuery(USER_ID, LikeTargetType.VIDEO, ids);

        for (Long id : ids) {
            assertFalse(result.get(id).isLiked());
            assertEquals(0L, result.get(id).getLikeCount());
            verify(likeCache).putCount(LikeTargetType.VIDEO, id, 0L);
        }
    }

    private LikeServiceImpl createService(LikeTargetValidator validator) {
        List<LikeTargetValidator> validators = validator == null
                ? Collections.emptyList() : Collections.singletonList(validator);
        return new LikeServiceImpl(likeMapper, likeCountMapper, likeCache,
                new LikeTargetValidatorRegistry(validators), snowflakeId);
    }

    private LikeCount countRow(Long targetId, Long likeCount) {
        LikeCount row = new LikeCount();
        row.setTargetId(targetId);
        row.setLikeCount(likeCount);
        return row;
    }

    private static class FakeValidator implements LikeTargetValidator {

        private final boolean likeable;

        FakeValidator(boolean likeable) {
            this.likeable = likeable;
        }

        @Override
        public LikeTargetType targetType() {
            return LikeTargetType.VIDEO;
        }

        @Override
        public boolean isLikeable(Long targetId) {
            return likeable;
        }
    }
}
