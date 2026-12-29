package com.chenyie7.fox.service.video.api;

import com.chenyie7.fox.service.interaction.coin.api.CoinTargetResolver;
import com.chenyie7.fox.service.interaction.coin.constant.CoinConstants;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 投币目标解析实现：仅允许对存在、未删除且已过审（未下架）的视频投币。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@Service
@RequiredArgsConstructor
public class VideoCoinTargetResolver implements CoinTargetResolver {

    private final VideoMapper videoMapper;

    @Override
    public String targetType() {
        return CoinConstants.TARGET_TYPE_VIDEO;
    }

    @Override
    public Long resolveAuthorId(Long targetId) {
        if (targetId == null) {
            return null;
        }
        Video video = videoMapper.selectById(targetId);
        if (video == null || Boolean.TRUE.equals(video.getDeleted())) {
            return null;
        }
        if (!Integer.valueOf(VideoStatus.APPROVED).equals(video.getStatus())) {
            return null;
        }
        return video.getUserId();
    }
}
