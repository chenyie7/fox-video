package com.chenyie7.fox.service.video.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.service.user.api.UserApi;
import com.chenyie7.fox.service.user.api.UserBriefVO;
import com.chenyie7.fox.service.video.config.VideoProperties;
import com.chenyie7.fox.service.video.constant.VideoConstants;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.exception.VideoErrorCodeEnum;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import com.chenyie7.fox.service.video.vo.AdminVideoAuthorVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoAuthorVO;
import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 视频展示与播放地址公共支撑：作者信息、分类名称、分页结果与预签名地址组装。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VideoViewSupport {

    private static final String DELETED_USER_NICKNAME = "用户已注销";

    private static final Duration DEFAULT_PLAY_URL_EXPIRE = Duration.ofHours(2);

    private final VideoMapper videoMapper;

    private final CategoryService categoryService;

    private final UserApi userApi;

    private final StorageService storageService;

    private final AvatarUrlResolver avatarUrlResolver;

    private final VideoProperties videoProperties;

    /**
     * 获取用户端播放地址：已通过稿件对非作者增加播放次数；未通过稿件仅作者可预览。
     */
    public PlayUrlVO getUserPlayUrl(Long currentUserId, Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_NOT_FOUND);
        }
        boolean isAuthor = currentUserId != null && Objects.equals(currentUserId, video.getUserId());
        int status = video.getStatus() == null ? VideoStatus.DRAFT : video.getStatus();
        if (status == VideoStatus.APPROVED) {
            if (!isAuthor) {
                videoMapper.incrementViewCount(video.getId(), VideoStatus.APPROVED);
            }
        } else if (!isAuthor) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_NOT_FOUND);
        }
        return presignPlayUrl(video, videoId);
    }

    /**
     * 获取管理端播放地址：任意未删除状态可获取，不增加播放次数。
     */
    public PlayUrlVO getAdminPlayUrl(Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_NOT_FOUND);
        }
        return presignPlayUrl(video, videoId);
    }

    /**
     * 提取分页查询记录，空结果返回空列表。
     */
    public List<Video> pageRecords(Page<Video> result) {
        if (result == null || result.getRecords() == null) {
            return Collections.emptyList();
        }
        return result.getRecords();
    }

    /**
     * 收集稿件涉及的用户 ID。
     */
    public Set<Long> collectUserIds(List<Video> videos) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Video video : videos) {
            if (video != null && video.getUserId() != null) {
                ids.add(video.getUserId());
            }
        }
        return ids;
    }

    /**
     * 批量构建用户端作者信息，缺失用户降级为“用户已注销”。
     */
    public Map<Long, VideoAuthorVO> buildPublicAuthors(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, UserBriefVO> userMap = loadUserMap(userIds);
        Map<Long, VideoAuthorVO> result = new HashMap<>();
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            UserBriefVO user = userMap.get(userId);
            VideoAuthorVO author = new VideoAuthorVO();
            author.setUserId(userId);
            if (user == null) {
                author.setNickname(DELETED_USER_NICKNAME);
                author.setAvatarUrl("");
            } else {
                author.setNickname(user.getNickname() == null ? "" : user.getNickname());
                author.setAvatarUrl(avatarUrlResolver.resolve(user.getAvatarUrl()));
            }
            result.put(userId, author);
        }
        return result;
    }

    /**
     * 批量构建管理端作者信息，缺失用户降级为“用户已注销”。
     */
    public Map<Long, AdminVideoAuthorVO> buildAdminAuthors(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, UserBriefVO> userMap = loadUserMap(userIds);
        Map<Long, AdminVideoAuthorVO> result = new HashMap<>();
        for (Long userId : userIds) {
            if (userId == null) {
                continue;
            }
            UserBriefVO user = userMap.get(userId);
            AdminVideoAuthorVO author = new AdminVideoAuthorVO();
            author.setUserId(userId);
            author.setNickname(user == null
                    ? DELETED_USER_NICKNAME
                    : (user.getNickname() == null ? "" : user.getNickname()));
            result.put(userId, author);
        }
        return result;
    }

    /**
     * 批量解析稿件分类名称（含已删除分类）。
     */
    public Map<Long, String> resolveCategoryNames(List<Video> videos) {
        Set<Long> categoryIds = new LinkedHashSet<>();
        for (Video video : videos) {
            if (video != null && video.getCategoryId() != null
                    && video.getCategoryId() != VideoConstants.NO_CATEGORY_ID) {
                categoryIds.add(video.getCategoryId());
            }
        }
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return categoryService.getNameMapIncludingDeleted(categoryIds);
    }

    /**
     * 解析单个稿件分类名称（含已删除分类）。
     */
    public String resolveCategoryName(Long categoryId) {
        if (categoryId == null || categoryId == VideoConstants.NO_CATEGORY_ID) {
            return "";
        }
        Map<Long, String> names = categoryService.getNameMapIncludingDeleted(Collections.singletonList(categoryId));
        return names.getOrDefault(categoryId, "");
    }

    private PlayUrlVO presignPlayUrl(Video video, Long videoId) {
        String sourcePath = video.getSourcePath() == null ? "" : video.getSourcePath();
        if (!StringUtils.hasText(sourcePath)) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_SOURCE_REQUIRED);
        }
        String objectKey = sourcePath.startsWith("/") ? sourcePath.substring(1) : sourcePath;
        if (objectKey.isEmpty()) {
            throw new BizException(VideoErrorCodeEnum.VIDEO_SOURCE_REQUIRED);
        }
        Duration expire = videoProperties.getPlayUrlExpire() == null
                ? DEFAULT_PLAY_URL_EXPIRE : videoProperties.getPlayUrlExpire();
        String playUrl;
        try {
            playUrl = storageService.presignGetUrl(objectKey, expire);
        } catch (StorageException ex) {
            log.warn("生成播放地址失败, videoId={}", videoId, ex);
            throw new BizException(VideoErrorCodeEnum.VIDEO_STORAGE_ERROR);
        }
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl(playUrl);
        vo.setExpiresInSeconds(expire.getSeconds());
        return vo;
    }

    private Map<Long, UserBriefVO> loadUserMap(Collection<Long> userIds) {
        List<UserBriefVO> users = userApi.getUserBriefList(userIds);
        Map<Long, UserBriefVO> userMap = new HashMap<>();
        if (users != null) {
            for (UserBriefVO user : users) {
                if (user != null && user.getUserId() != null) {
                    userMap.put(user.getUserId(), user);
                }
            }
        }
        return userMap;
    }
}
