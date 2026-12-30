package com.chenyie7.fox.service.video.api;

import com.chenyie7.fox.service.interaction.api.FavoriteTargetValidator;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 视频收藏目标校验实现：仅允许收藏存在、未删除且已过审（未下架）的视频。
 *
 * @author chenyie7
 * @since 2026-12-29
 */
@Service
@RequiredArgsConstructor
public class VideoFavoriteTargetValidator implements FavoriteTargetValidator {

    private final VideoMapper videoMapper;

    @Override
    public FavoriteTargetTypeEnum targetType() {
        return FavoriteTargetTypeEnum.VIDEO;
    }

    @Override
    public boolean isFavoritable(Long targetId) {
        if (targetId == null) {
            return false;
        }
        Video video = videoMapper.selectById(targetId);
        if (video == null || Boolean.TRUE.equals(video.getDeleted())) {
            return false;
        }
        return Integer.valueOf(VideoStatus.APPROVED).equals(video.getStatus());
    }
}
