package com.chenyie7.fox.service.video.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.service.user.api.UserApi;
import com.chenyie7.fox.service.user.api.UserBriefVO;
import com.chenyie7.fox.service.video.config.VideoProperties;
import com.chenyie7.fox.service.video.constant.VideoConstants;
import com.chenyie7.fox.service.video.constant.VideoOperatorType;
import com.chenyie7.fox.service.video.constant.VideoReviewAction;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.dto.AdminVideoQuery;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.entity.VideoReviewLog;
import com.chenyie7.fox.service.video.entity.VideoTag;
import com.chenyie7.fox.service.video.exception.VideoErrorCode;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import com.chenyie7.fox.service.video.mapper.VideoReviewLogMapper;
import com.chenyie7.fox.service.video.mapper.VideoTagMapper;
import com.chenyie7.fox.service.video.vo.AdminVideoAuthorVO;
import com.chenyie7.fox.service.video.vo.AdminVideoDetailVO;
import com.chenyie7.fox.service.video.vo.AdminVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoReviewLogVO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 管理端视频审核服务：稿件列表、详情、播放地址与审核动作。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminVideoService {

    private static final String DELETED_USER_NICKNAME = "用户已注销";

    private static final int MAX_REASON_LENGTH = 500;

    private static final LocalDateTime SENTINEL_TIME = LocalDateTime.of(1970, 1, 1, 0, 0);

    private static final Duration DEFAULT_PLAY_URL_EXPIRE = Duration.ofHours(2);

    private final VideoMapper videoMapper;

    private final VideoTagMapper videoTagMapper;

    private final VideoReviewLogMapper reviewLogMapper;

    private final CategoryService categoryService;

    private final UserApi userApi;

    private final StorageService storageService;

    private final AvatarUrlResolver avatarUrlResolver;

    private final VideoProperties videoProperties;

    /**
     * 分页查询未删除视频稿件，支持状态、分类、作者筛选。
     */
    public PageVO<AdminVideoItemVO> list(AdminVideoQuery query) {
        AdminVideoQuery actual = query == null ? new AdminVideoQuery() : query;
        Page<Video> page = actual.toPage();
        LambdaQueryWrapper<Video> wrapper = Wrappers.<Video>lambdaQuery();
        if (actual.getStatus() != null) {
            wrapper.eq(Video::getStatus, actual.getStatus());
        }
        if (actual.getCategoryId() != null) {
            wrapper.eq(Video::getCategoryId, actual.getCategoryId());
        }
        if (actual.getUserId() != null) {
            wrapper.eq(Video::getUserId, actual.getUserId());
        }
        wrapper.orderByDesc(Video::getCreateTime).orderByDesc(Video::getId);
        Page<Video> result = videoMapper.selectPage(page, wrapper);
        List<Video> records = pageRecords(result);
        Map<Long, AdminVideoAuthorVO> authorMap = buildAuthors(collectUserIds(records));
        Map<Long, String> categoryNames = resolveCategoryNames(records);
        List<AdminVideoItemVO> items = new ArrayList<>(records.size());
        for (Video video : records) {
            AdminVideoItemVO item = new AdminVideoItemVO();
            item.setVideoId(video.getId());
            item.setTitle(normalizeText(video.getTitle()));
            item.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
            item.setAuthor(authorMap.get(video.getUserId()));
            item.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
            item.setCategoryName(categoryNames.getOrDefault(video.getCategoryId(), ""));
            item.setStatus(statusOf(video));
            item.setViewCount(viewCountOf(video));
            item.setPublishTime(normalizeTime(video.getPublishTime()));
            item.setRejectReason(normalizeText(video.getRejectReason()));
            item.setReviewAdminId(video.getReviewAdminId() == null
                    ? VideoConstants.NO_ADMIN_ID : video.getReviewAdminId());
            item.setReviewTime(normalizeTime(video.getReviewTime()));
            item.setCreateTime(video.getCreateTime());
            item.setUpdateTime(video.getUpdateTime());
            items.add(item);
        }
        long total = result == null ? 0L : result.getTotal();
        return PageVO.of(items, total, page.getCurrent(), page.getSize());
    }

    /**
     * 查询任意未删除状态稿件详情及审核流水。
     */
    public AdminVideoDetailVO detail(Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        AdminVideoDetailVO vo = new AdminVideoDetailVO();
        vo.setVideoId(video.getId());
        vo.setTitle(normalizeText(video.getTitle()));
        vo.setIntro(normalizeText(video.getIntro()));
        vo.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
        vo.setCategoryName(resolveCategoryName(video.getCategoryId()));
        vo.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
        vo.setTags(loadTagNames(video.getId()));
        vo.setAuthor(buildAuthors(Collections.singletonList(video.getUserId())).get(video.getUserId()));
        vo.setStatus(statusOf(video));
        vo.setViewCount(viewCountOf(video));
        vo.setPublishTime(normalizeTime(video.getPublishTime()));
        vo.setRejectReason(normalizeText(video.getRejectReason()));
        vo.setReviewAdminId(video.getReviewAdminId() == null ? VideoConstants.NO_ADMIN_ID : video.getReviewAdminId());
        vo.setReviewTime(normalizeTime(video.getReviewTime()));
        vo.setVersion(versionOf(video));
        vo.setReviewLogs(loadReviewLogs(video.getId()));
        vo.setCreateTime(video.getCreateTime());
        vo.setUpdateTime(video.getUpdateTime());
        return vo;
    }

    /**
     * 管理端获取任意未删除状态稿件的预签名播放地址，不增加播放次数、不写流水。
     */
    public PlayUrlVO getPlayUrl(Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        String sourcePath = normalizeText(video.getSourcePath());
        if (!StringUtils.hasText(sourcePath)) {
            throw new BizException(VideoErrorCode.VIDEO_SOURCE_REQUIRED);
        }
        String objectKey = sourcePath.startsWith("/") ? sourcePath.substring(1) : sourcePath;
        if (objectKey.isEmpty()) {
            throw new BizException(VideoErrorCode.VIDEO_SOURCE_REQUIRED);
        }
        Duration expire = videoProperties.getPlayUrlExpire() == null
                ? DEFAULT_PLAY_URL_EXPIRE : videoProperties.getPlayUrlExpire();
        String playUrl;
        try {
            playUrl = storageService.presignGetUrl(objectKey, expire);
        } catch (StorageException ex) {
            log.warn("管理端生成播放地址失败, videoId={}", videoId, ex);
            throw new BizException(VideoErrorCode.VIDEO_STORAGE_ERROR);
        }
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl(playUrl);
        vo.setExpiresInSeconds(expire.getSeconds());
        return vo;
    }

    /**
     * 审核通过：仅待审核可操作，状态变已通过并更新发布时间。
     */
    @Transactional
    public void approve(Long adminId, Long videoId, Integer version) {
        executeReview(adminId, videoId, version, VideoStatus.PENDING_REVIEW, VideoStatus.APPROVED,
                "", true, VideoReviewAction.APPROVE);
    }

    /**
     * 审核驳回：仅待审核可操作，记录驳回理由。
     */
    @Transactional
    public void reject(Long adminId, Long videoId, Integer version, String reason) {
        String normalizedReason = normalizeReason(reason, VideoErrorCode.VIDEO_REJECT_REASON_REQUIRED, "驳回理由");
        executeReview(adminId, videoId, version, VideoStatus.PENDING_REVIEW, VideoStatus.REJECTED,
                normalizedReason, false, VideoReviewAction.REJECT);
    }

    /**
     * 下架：仅已通过可操作，记录下架原因，保持原发布时间。
     */
    @Transactional
    public void takedown(Long adminId, Long videoId, Integer version, String reason) {
        String normalizedReason = normalizeReason(reason,
                VideoErrorCode.VIDEO_TAKEDOWN_REASON_REQUIRED, "下架原因");
        executeReview(adminId, videoId, version, VideoStatus.APPROVED, VideoStatus.TAKEN_DOWN,
                normalizedReason, false, VideoReviewAction.TAKEDOWN);
    }

    /**
     * 恢复上架：仅已下架可操作，清空原因并保持原发布时间。
     */
    @Transactional
    public void relist(Long adminId, Long videoId, Integer version) {
        executeReview(adminId, videoId, version, VideoStatus.TAKEN_DOWN, VideoStatus.APPROVED,
                "", false, VideoReviewAction.RELIST);
    }

    private void executeReview(Long adminId, Long videoId, Integer version, int expectedStatus, int targetStatus,
                               String rejectReason, boolean updatePublishTime, int action) {
        if (videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        if (version == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "版本号不能为空");
        }
        Video existing = videoMapper.selectById(videoId);
        if (existing == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime publishTime = updatePublishTime ? now : null;
        int updated = videoMapper.updateForReview(videoId, version, expectedStatus, targetStatus,
                adminId, now, rejectReason, publishTime);
        if (updated == 0) {
            Video latest = videoMapper.selectById(videoId);
            if (latest == null) {
                throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
            }
            throw new BizException(VideoErrorCode.VIDEO_VERSION_CONFLICT);
        }
        VideoReviewLog log = new VideoReviewLog();
        log.setVideoId(videoId);
        log.setAction(action);
        log.setOperatorType(VideoOperatorType.ADMIN);
        log.setOperatorId(adminId);
        log.setReason(rejectReason == null ? "" : rejectReason);
        reviewLogMapper.insert(log);
    }

    private String normalizeReason(String reason, VideoErrorCode requiredCode, String fieldName) {
        if (reason == null) {
            throw new BizException(requiredCode);
        }
        String trimmed = reason.trim();
        if (trimmed.isEmpty()) {
            throw new BizException(requiredCode);
        }
        if (trimmed.length() > MAX_REASON_LENGTH) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, fieldName + "长度不能超过 500 字");
        }
        return trimmed;
    }

    private List<VideoReviewLogVO> loadReviewLogs(Long videoId) {
        List<VideoReviewLog> logs = reviewLogMapper.selectList(Wrappers.<VideoReviewLog>lambdaQuery()
                .eq(VideoReviewLog::getVideoId, videoId)
                .orderByAsc(VideoReviewLog::getCreateTime)
                .orderByAsc(VideoReviewLog::getId));
        List<VideoReviewLogVO> result = new ArrayList<>(logs == null ? 0 : logs.size());
        if (logs != null) {
            for (VideoReviewLog log : logs) {
                if (log == null) {
                    continue;
                }
                VideoReviewLogVO vo = new VideoReviewLogVO();
                vo.setId(log.getId());
                vo.setAction(log.getAction());
                vo.setOperatorType(log.getOperatorType());
                vo.setOperatorId(log.getOperatorId());
                vo.setReason(log.getReason() == null ? "" : log.getReason());
                vo.setCreateTime(log.getCreateTime());
                result.add(vo);
            }
        }
        return result;
    }

    private List<String> loadTagNames(Long videoId) {
        List<VideoTag> tags = videoTagMapper.selectList(Wrappers.<VideoTag>lambdaQuery()
                .eq(VideoTag::getVideoId, videoId)
                .orderByAsc(VideoTag::getId));
        List<String> names = new ArrayList<>(tags == null ? 0 : tags.size());
        if (tags != null) {
            for (VideoTag tag : tags) {
                if (tag != null && tag.getTagName() != null) {
                    names.add(tag.getTagName());
                }
            }
        }
        return names;
    }

    private Map<Long, AdminVideoAuthorVO> buildAuthors(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<UserBriefVO> users = userApi.getUserBriefList(userIds);
        Map<Long, UserBriefVO> userMap = new HashMap<>();
        if (users != null) {
            for (UserBriefVO user : users) {
                if (user != null && user.getUserId() != null) {
                    userMap.put(user.getUserId(), user);
                }
            }
        }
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

    private Set<Long> collectUserIds(List<Video> videos) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Video video : videos) {
            if (video != null && video.getUserId() != null) {
                ids.add(video.getUserId());
            }
        }
        return ids;
    }

    private Map<Long, String> resolveCategoryNames(List<Video> videos) {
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

    private String resolveCategoryName(Long categoryId) {
        if (categoryId == null || categoryId == VideoConstants.NO_CATEGORY_ID) {
            return "";
        }
        Map<Long, String> names = categoryService.getNameMapIncludingDeleted(Collections.singletonList(categoryId));
        return names.getOrDefault(categoryId, "");
    }

    private List<Video> pageRecords(Page<Video> result) {
        if (result == null || result.getRecords() == null) {
            return Collections.emptyList();
        }
        return result.getRecords();
    }

    private String normalizeText(String value) {
        return value == null ? "" : value;
    }

    private int statusOf(Video video) {
        return video.getStatus() == null ? VideoStatus.DRAFT : video.getStatus();
    }

    private int versionOf(Video video) {
        return video.getVersion() == null ? 0 : video.getVersion();
    }

    private long viewCountOf(Video video) {
        return video.getViewCount() == null ? 0L : video.getViewCount();
    }

    private LocalDateTime normalizeTime(LocalDateTime time) {
        if (time == null || !time.isAfter(SENTINEL_TIME)) {
            return null;
        }
        return time;
    }
}
