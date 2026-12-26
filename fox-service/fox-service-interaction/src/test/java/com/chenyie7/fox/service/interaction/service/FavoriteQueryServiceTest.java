package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.api.FavoriteQueryResult;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * FavoriteQueryServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class FavoriteQueryServiceTest {

    @Mock
    private FavoriteItemMapper itemMapper;

    @Mock
    private FavoriteCountService countService;

    private FavoriteQueryService queryService;

    @BeforeEach
    void setUp() {
        queryService = new FavoriteQueryService(itemMapper, countService);
    }

    @Test
    void shouldReturnFavoritedAndCachedCountWhenUserHasFavoritedTarget() {
        when(countService.getCount(FavoriteTargetType.VIDEO, 10L)).thenReturn(5L);
        when(itemMapper.existsByUserAndTarget(1L, 1, 10L)).thenReturn(1);

        FavoriteQueryResult result = queryService.query(1L, "VIDEO", 10L);

        assertTrue(result.isFavorited());
        assertEquals(5L, result.getFavoriteCount());
    }

    @Test
    void shouldReturnNotFavoritedWhenUserHasNotFavoritedTarget() {
        when(countService.getCount(FavoriteTargetType.VIDEO, 10L)).thenReturn(3L);
        when(itemMapper.existsByUserAndTarget(1L, 1, 10L)).thenReturn(null);

        FavoriteQueryResult result = queryService.query(1L, "VIDEO", 10L);

        assertFalse(result.isFavorited());
        assertEquals(3L, result.getFavoriteCount());
    }

    @Test
    void shouldReturnNotFavoritedButCountWhenUserIdNull() {
        when(countService.getCount(FavoriteTargetType.VIDEO, 10L)).thenReturn(8L);

        FavoriteQueryResult result = queryService.query(null, "VIDEO", 10L);

        assertFalse(result.isFavorited());
        assertEquals(8L, result.getFavoriteCount());
        verifyNoInteractions(itemMapper);
    }

    @Test
    void shouldReturnFalseAndZeroWhenTargetTypeUnknown() {
        FavoriteQueryResult result = queryService.query(1L, "AUDIO", 10L);

        assertFalse(result.isFavorited());
        assertEquals(0L, result.getFavoriteCount());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldReturnFalseAndZeroWhenTargetIdOrTypeNull() {
        FavoriteQueryResult nullTarget = queryService.query(1L, "VIDEO", null);
        FavoriteQueryResult nullType = queryService.query(1L, null, 10L);

        assertFalse(nullTarget.isFavorited());
        assertEquals(0L, nullTarget.getFavoriteCount());
        assertFalse(nullType.isFavorited());
        assertEquals(0L, nullType.getFavoriteCount());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldReturnBatchResultsWithFavoritedFlagsAndCounts() {
        when(countService.getCounts(FavoriteTargetType.VIDEO, Arrays.asList(1L, 2L, 3L)))
                .thenReturn(counts(1L, 4L, 2L, 4L, 3L, 0L));
        when(itemMapper.selectFavoritedTargetIds(1L, 1, Arrays.asList(1L, 2L, 3L)))
                .thenReturn(Arrays.asList(1L, 3L));

        Map<Long, FavoriteQueryResult> result =
                queryService.batchQuery(1L, "VIDEO", Arrays.asList(1L, 2L, 3L, 1L));

        assertEquals(Arrays.asList(1L, 2L, 3L), Arrays.asList(result.keySet().toArray(new Long[0])));
        assertTrue(result.get(1L).isFavorited());
        assertEquals(4L, result.get(1L).getFavoriteCount());
        assertFalse(result.get(2L).isFavorited());
        assertEquals(4L, result.get(2L).getFavoriteCount());
        assertTrue(result.get(3L).isFavorited());
        assertEquals(0L, result.get(3L).getFavoriteCount());
    }

    @Test
    void shouldReturnBatchResultsWithoutFavoritedWhenUserIdNull() {
        when(countService.getCounts(FavoriteTargetType.VIDEO, Arrays.asList(1L, 2L)))
                .thenReturn(counts(1L, 4L, 2L, 6L));

        Map<Long, FavoriteQueryResult> result = queryService.batchQuery(null, "VIDEO", Arrays.asList(1L, 2L));

        assertFalse(result.get(1L).isFavorited());
        assertEquals(4L, result.get(1L).getFavoriteCount());
        assertFalse(result.get(2L).isFavorited());
        assertEquals(6L, result.get(2L).getFavoriteCount());
        verifyNoInteractions(itemMapper);
    }

    @Test
    void shouldReturnFalseAndZeroForEveryTargetWhenBatchTargetTypeUnknown() {
        Map<Long, FavoriteQueryResult> result = queryService.batchQuery(1L, "AUDIO", Arrays.asList(1L, 2L));

        assertEquals(2, result.size());
        assertFalse(result.get(1L).isFavorited());
        assertEquals(0L, result.get(1L).getFavoriteCount());
        assertFalse(result.get(2L).isFavorited());
        assertEquals(0L, result.get(2L).getFavoriteCount());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldReturnEmptyBatchMapWhenNoTargets() {
        assertTrue(queryService.batchQuery(1L, "VIDEO", null).isEmpty());
        assertTrue(queryService.batchQuery(1L, "VIDEO", Collections.emptyList()).isEmpty());
        assertTrue(queryService.batchQuery(1L, "VIDEO", Arrays.asList(null, null)).isEmpty());

        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldHandleNullFavoritedIdsAndMissingCountsInBatch() {
        when(countService.getCounts(FavoriteTargetType.VIDEO, Collections.singletonList(1L))).thenReturn(new HashMap<>());
        when(itemMapper.selectFavoritedTargetIds(1L, 1, Collections.singletonList(1L))).thenReturn(null);

        Map<Long, FavoriteQueryResult> result = queryService.batchQuery(1L, "VIDEO", Collections.singletonList(1L));

        assertFalse(result.get(1L).isFavorited());
        assertEquals(0L, result.get(1L).getFavoriteCount());
        verify(countService).getCounts(FavoriteTargetType.VIDEO, Collections.singletonList(1L));
        verify(itemMapper).selectFavoritedTargetIds(1L, 1, Collections.singletonList(1L));
        verifyNoMoreInteractions(itemMapper, countService);
    }

    private static Map<Long, Long> counts(Object... pairs) {
        Map<Long, Long> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((Long) pairs[i], (Long) pairs[i + 1]);
        }
        return map;
    }
}
