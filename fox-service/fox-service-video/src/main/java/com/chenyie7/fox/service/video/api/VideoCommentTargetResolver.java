package com.chenyie7.fox.service.video.api;

import com.chenyie7.fox.service.interaction.api.CommentTargetResolver;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 评论目标解析实现：基于视频稿件校验可评论性与作者归属。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Service
@RequiredArgsConstructor
public class VideoCommentTargetResolver implements CommentTargetResolver {

    private final VideoMapper videoMapper;

    @Override
    public Long resolveCommentableOwnerId(Long videoId) {
        Video video = loadLiveVideo(videoId);
        if (video == null || !Integer.valueOf(VideoStatus.APPROVED).equals(video.getStatus())) {
            return null;
        }
        return video.getUserId();
    }

    @Override
    public Long findOwnerId(Long videoId) {
        Video video = loadLiveVideo(videoId);
        return video == null ? null : video.getUserId();
    }

    private Video loadLiveVideo(Long videoId) {
        if (videoId == null) {
            return null;
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null || Boolean.TRUE.equals(video.getDeleted())) {
            return null;
        }
        return video;
    }
}
