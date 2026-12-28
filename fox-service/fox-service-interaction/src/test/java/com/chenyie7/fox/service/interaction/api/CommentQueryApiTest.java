package com.chenyie7.fox.service.interaction.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.service.interaction.mapper.CommentMapper;
import com.chenyie7.fox.service.interaction.model.VideoCommentCount;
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
class CommentQueryApiTest {

    @Mock
    private CommentMapper commentMapper;

    private CommentQueryApiImpl commentQueryApi;

    @BeforeEach
    void setUp() {
        commentQueryApi = new CommentQueryApiImpl(commentMapper);
    }

    @Test
    void shouldReturnCountWhenCountByVideoId() {
        when(commentMapper.countByVideoId(10L)).thenReturn(5L);

        assertEquals(5L, commentQueryApi.countByVideoId(10L));
    }

    @Test
    void shouldReturnZeroWhenCountByVideoIdGivenNull() {
        assertEquals(0L, commentQueryApi.countByVideoId(null));
        verifyNoInteractions(commentMapper);
    }

    @Test
    void shouldReturnEmptyMapWhenCountByVideoIdsGivenNullEmptyOrAllNull() {
        assertTrue(commentQueryApi.countByVideoIds(null).isEmpty());
        assertTrue(commentQueryApi.countByVideoIds(Collections.emptyList()).isEmpty());
        assertTrue(commentQueryApi.countByVideoIds(Arrays.asList(null, null)).isEmpty());
        verifyNoInteractions(commentMapper);
    }

    @Test
    void shouldReturnZeroForVideosWithoutDataAndFillFoundCounts() {
        when(commentMapper.countGroupByVideoIds(any())).thenReturn(List.of(
                count(10L, 5L),
                count(30L, 9L)));

        Map<Long, Long> result = commentQueryApi.countByVideoIds(Arrays.asList(10L, 20L, 10L, null));

        assertEquals(2, result.size());
        assertEquals(5L, result.get(10L));
        assertEquals(0L, result.get(20L));
        assertFalse(result.containsKey(30L));
        ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(commentMapper).countGroupByVideoIds(captor.capture());
        assertEquals(List.of(10L, 20L), List.copyOf(captor.getValue()));
    }

    @Test
    void shouldReturnAllZeroWhenMapperReturnsNull() {
        when(commentMapper.countGroupByVideoIds(any())).thenReturn(null);

        Map<Long, Long> result = commentQueryApi.countByVideoIds(List.of(1L, 2L));

        assertEquals(0L, result.get(1L));
        assertEquals(0L, result.get(2L));
    }

    @Test
    void shouldTreatNullCountAsZeroAndSkipNullRows() {
        when(commentMapper.countGroupByVideoIds(any())).thenReturn(Arrays.asList(
                null,
                count(null, 8L),
                count(1L, null)));

        Map<Long, Long> result = commentQueryApi.countByVideoIds(List.of(1L));

        assertEquals(1, result.size());
        assertEquals(0L, result.get(1L));
    }

    private VideoCommentCount count(Long videoId, Long count) {
        VideoCommentCount videoCommentCount = new VideoCommentCount();
        videoCommentCount.setVideoId(videoId);
        videoCommentCount.setCommentCount(count);
        return videoCommentCount;
    }
}
