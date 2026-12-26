package com.chenyie7.fox.service.interaction.api;

import com.chenyie7.fox.service.interaction.mapper.CommentMapper;
import com.chenyie7.fox.service.interaction.model.VideoCommentCount;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 评论统计查询接口实现：一次索引查询统计未删除评论数，不做缓存。
 */
@Service
@RequiredArgsConstructor
public class CommentQueryApiImpl implements CommentQueryApi {

    private final CommentMapper commentMapper;

    @Override
    public long countByVideoId(Long videoId) {
        if (videoId == null) {
            return 0L;
        }
        return commentMapper.countByVideoId(videoId);
    }

    @Override
    public Map<Long, Long> countByVideoIds(Collection<Long> videoIds) {
        if (videoIds == null || videoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<Long> distinctIds = new LinkedHashSet<>();
        for (Long videoId : videoIds) {
            if (videoId != null) {
                distinctIds.add(videoId);
            }
        }
        if (distinctIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long videoId : distinctIds) {
            result.put(videoId, 0L);
        }
        List<VideoCommentCount> counts = commentMapper.countGroupByVideoIds(distinctIds);
        if (counts == null) {
            return result;
        }
        for (VideoCommentCount count : counts) {
            if (count != null && count.getVideoId() != null && distinctIds.contains(count.getVideoId())) {
                result.put(count.getVideoId(), count.getCommentCount() == null ? 0L : count.getCommentCount());
            }
        }
        return result;
    }
}
