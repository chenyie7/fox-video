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
import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.file.api.CompletedFileVO;
import com.chenyie7.fox.service.file.api.FileApi;
import com.chenyie7.fox.service.user.api.UserApi;
import com.chenyie7.fox.service.user.api.UserBriefVO;
import com.chenyie7.fox.service.video.config.VideoProperties;
import com.chenyie7.fox.service.video.constant.VideoConstants;
import com.chenyie7.fox.service.video.constant.VideoOperatorType;
import com.chenyie7.fox.service.video.constant.VideoReviewAction;
import com.chenyie7.fox.service.video.constant.VideoStatus;
import com.chenyie7.fox.service.video.dto.MyVideoQuery;
import com.chenyie7.fox.service.video.dto.UserVideoQuery;
import com.chenyie7.fox.service.video.dto.VideoCreateRequest;
import com.chenyie7.fox.service.video.dto.VideoUpdateRequest;
import com.chenyie7.fox.service.video.entity.Video;
import com.chenyie7.fox.service.video.entity.VideoReviewLog;
import com.chenyie7.fox.service.video.entity.VideoTag;
import com.chenyie7.fox.service.video.exception.VideoErrorCode;
import com.chenyie7.fox.service.video.mapper.VideoMapper;
import com.chenyie7.fox.service.video.mapper.VideoReviewLogMapper;
import com.chenyie7.fox.service.video.mapper.VideoTagMapper;
import com.chenyie7.fox.service.video.vo.MyVideoDetailVO;
import com.chenyie7.fox.service.video.vo.MyVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoAuthorVO;
import com.chenyie7.fox.service.video.vo.VideoCardVO;
import com.chenyie7.fox.service.video.vo.VideoCreateVO;
import com.chenyie7.fox.service.video.vo.VideoDetailVO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 用户端视频稿件服务：草稿创建、编辑、提交、撤回、删除、我的稿件、公开访问与播放地址。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoService {

    private static final String FILE_SCENE_COVER = "VIDEO_COVER";

    private static final String FILE_SCENE_SOURCE = "VIDEO_SOURCE";

    private static final String DELETED_USER_NICKNAME = "用户已注销";

    private static final int MAX_TITLE_LENGTH = 100;

    private static final int MAX_INTRO_LENGTH = 2000;

    private static final LocalDateTime SENTINEL_TIME = LocalDateTime.of(1970, 1, 1, 0, 0);

    private static final Duration DEFAULT_PLAY_URL_EXPIRE = Duration.ofHours(2);

    private final VideoMapper videoMapper;

    private final VideoTagMapper videoTagMapper;

    private final VideoReviewLogMapper reviewLogMapper;

    private final CategoryService categoryService;

    private final FileApi fileApi;

    private final UserApi userApi;

    private final StorageService storageService;

    private final AvatarUrlResolver avatarUrlResolver;

    private final VideoProperties videoProperties;

    /**
     * 创建视频草稿。
     */
    @Transactional
    public VideoCreateVO create(Long userId, VideoCreateRequest request) {
        VideoCreateRequest actual = request == null ? new VideoCreateRequest() : request;
        String title = normalizeText(actual.getTitle());
        validateTitleLength(title);
        String intro = normalizeText(actual.getIntro());
        validateIntroLength(intro);
        Long categoryId = actual.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : actual.getCategoryId();
        if (categoryId != VideoConstants.NO_CATEGORY_ID) {
            categoryService.requireActive(categoryId);
        }
        String coverPath = "";
        if (StringUtils.hasText(actual.getCoverFileNo())) {
            coverPath = resolveResourcePath(userId, actual.getCoverFileNo(), FILE_SCENE_COVER);
        }
        String sourcePath = "";
        if (StringUtils.hasText(actual.getSourceFileNo())) {
            sourcePath = resolveResourcePath(userId, actual.getSourceFileNo(), FILE_SCENE_SOURCE);
        }
        List<String> tags = VideoTagRules.normalize(actual.getTags());

        Video video = new Video();
        video.setUserId(userId);
        video.setTitle(title);
        video.setIntro(intro);
        video.setCoverPath(coverPath);
        video.setSourcePath(sourcePath);
        video.setCategoryId(categoryId);
        video.setStatus(VideoStatus.DRAFT);
        video.setReviewAdminId(VideoConstants.NO_ADMIN_ID);
        video.setReviewTime(SENTINEL_TIME);
        video.setRejectReason("");
        video.setViewCount(VideoConstants.INITIAL_VIEW_COUNT);
        video.setPublishTime(SENTINEL_TIME);
        video.setVersion(VideoConstants.INITIAL_VERSION);
        videoMapper.insert(video);
        if (tags != null && !tags.isEmpty()) {
            insertTags(video.getId(), tags);
        }
        VideoCreateVO vo = new VideoCreateVO();
        vo.setVideoId(video.getId());
        return vo;
    }

    /**
     * 编辑视频稿件，按当前状态处理状态流转与审核流水。
     */
    @Transactional
    public void update(Long userId, VideoUpdateRequest request) {
        if (request == null || request.getVideoId() == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = loadOwnedVideo(userId, request.getVideoId());
        int currentStatus = statusOf(video);
        if (currentStatus == VideoStatus.TAKEN_DOWN) {
            throw new BizException(VideoErrorCode.VIDEO_STATUS_INVALID);
        }
        String title = normalizeText(request.getTitle());
        validateTitleLength(title);
        String intro = normalizeText(request.getIntro());
        validateIntroLength(intro);
        Long categoryId = request.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : request.getCategoryId();
        if (categoryId != VideoConstants.NO_CATEGORY_ID) {
            categoryService.requireActive(categoryId);
        }
        String coverPath = normalizeText(video.getCoverPath());
        if (StringUtils.hasText(request.getCoverFileNo())) {
            coverPath = resolveResourcePath(userId, request.getCoverFileNo(), FILE_SCENE_COVER);
        }
        String sourcePath = normalizeText(video.getSourcePath());
        boolean approvedSourceChanged = false;
        if (StringUtils.hasText(request.getSourceFileNo())) {
            String resolvedSourcePath = resolveResourcePath(userId, request.getSourceFileNo(), FILE_SCENE_SOURCE);
            if (currentStatus == VideoStatus.APPROVED && Objects.equals(resolvedSourcePath, sourcePath)) {
                approvedSourceChanged = false;
            } else {
                sourcePath = resolvedSourcePath;
                approvedSourceChanged = currentStatus == VideoStatus.APPROVED;
            }
        }
        List<String> newTags = request.getTags() == null
                ? null : VideoTagRules.normalize(request.getTags());
        int targetStatus = currentStatus;
        String rejectReason = normalizeText(video.getRejectReason());
        boolean writeSubmitLog = false;
        if (approvedSourceChanged) {
            targetStatus = VideoStatus.PENDING_REVIEW;
            rejectReason = "";
            writeSubmitLog = true;
        }
        int updated = videoMapper.updateForUserEdit(video.getId(), versionOf(video), currentStatus,
                title, intro, categoryId, coverPath, sourcePath, targetStatus, rejectReason, LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(VideoErrorCode.VIDEO_VERSION_CONFLICT);
        }
        if (request.getTags() != null) {
            replaceTags(video.getId(), newTags);
        }
        if (writeSubmitLog) {
            insertReviewLog(video.getId(), VideoReviewAction.SUBMIT, VideoOperatorType.USER, userId, "");
        }
    }

    /**
     * 提交稿件审核：仅草稿或已驳回可提交。
     */
    @Transactional
    public void submit(Long userId, Long videoId) {
        Video video = loadOwnedVideo(userId, videoId);
        int currentStatus = statusOf(video);
        if (currentStatus != VideoStatus.DRAFT && currentStatus != VideoStatus.REJECTED) {
            throw new BizException(VideoErrorCode.VIDEO_STATUS_INVALID);
        }
        String trimmedTitle = normalizeText(video.getTitle()).trim();
        if (trimmedTitle.isEmpty()) {
            throw new BizException(VideoErrorCode.VIDEO_TITLE_REQUIRED);
        }
        if (trimmedTitle.length() > MAX_TITLE_LENGTH) {
            throw new BizException(VideoErrorCode.VIDEO_TITLE_TOO_LONG);
        }
        if (!StringUtils.hasText(video.getSourcePath())) {
            throw new BizException(VideoErrorCode.VIDEO_SOURCE_REQUIRED);
        }
        if (!StringUtils.hasText(video.getCoverPath())) {
            throw new BizException(VideoErrorCode.VIDEO_COVER_REQUIRED);
        }
        Long categoryId = video.getCategoryId();
        if (categoryId == null || categoryId == VideoConstants.NO_CATEGORY_ID) {
            throw new BizException(VideoErrorCode.VIDEO_CATEGORY_INVALID);
        }
        categoryService.requireActive(categoryId);
        VideoTagRules.validateStored(loadTagNames(video.getId()));
        int updated = videoMapper.updateStatusTransition(video.getId(), versionOf(video), currentStatus,
                VideoStatus.PENDING_REVIEW, "", LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(VideoErrorCode.VIDEO_VERSION_CONFLICT);
        }
        insertReviewLog(video.getId(), VideoReviewAction.SUBMIT, VideoOperatorType.USER, userId, "");
    }

    /**
     * 撤回待审核稿件为草稿。
     */
    @Transactional
    public void withdraw(Long userId, Long videoId) {
        Video video = loadOwnedVideo(userId, videoId);
        int currentStatus = statusOf(video);
        if (currentStatus != VideoStatus.PENDING_REVIEW) {
            throw new BizException(VideoErrorCode.VIDEO_STATUS_INVALID);
        }
        int updated = videoMapper.updateStatusTransition(video.getId(), versionOf(video), currentStatus,
                VideoStatus.DRAFT, normalizeText(video.getRejectReason()), LocalDateTime.now());
        if (updated == 0) {
            throw new BizException(VideoErrorCode.VIDEO_VERSION_CONFLICT);
        }
        insertReviewLog(video.getId(), VideoReviewAction.WITHDRAW, VideoOperatorType.USER, userId, "");
    }

    /**
     * 逻辑删除本人任意状态稿件及全部标签，审核流水保留。
     */
    @Transactional
    public void delete(Long userId, Long videoId) {
        Video video = loadOwnedVideo(userId, videoId);
        videoMapper.deleteById(video.getId());
        videoTagMapper.delete(Wrappers.<VideoTag>lambdaQuery()
                .eq(VideoTag::getVideoId, video.getId()));
    }

    /**
     * 查看自己的稿件详情。
     */
    public MyVideoDetailVO getMyDetail(Long userId, Long videoId) {
        Video video = loadOwnedVideo(userId, videoId);
        MyVideoDetailVO vo = new MyVideoDetailVO();
        vo.setVideoId(video.getId());
        vo.setTitle(normalizeText(video.getTitle()));
        vo.setIntro(normalizeText(video.getIntro()));
        vo.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
        vo.setCategoryName(resolveCategoryName(video.getCategoryId()));
        vo.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
        vo.setTags(loadTagNames(video.getId()));
        vo.setStatus(statusOf(video));
        vo.setRejectReason(normalizeText(video.getRejectReason()));
        vo.setViewCount(viewCountOf(video));
        vo.setPublishTime(normalizeTime(video.getPublishTime()));
        vo.setCreateTime(video.getCreateTime());
        vo.setUpdateTime(video.getUpdateTime());
        vo.setVersion(versionOf(video));
        return vo;
    }

    /**
     * 分页查询我的稿件。
     */
    public PageVO<MyVideoItemVO> listMy(Long userId, MyVideoQuery query) {
        MyVideoQuery actual = query == null ? new MyVideoQuery() : query;
        Page<Video> page = actual.toPage();
        LambdaQueryWrapper<Video> wrapper = Wrappers.<Video>lambdaQuery()
                .eq(Video::getUserId, userId);
        if (actual.getStatus() != null) {
            wrapper.eq(Video::getStatus, actual.getStatus());
        }
        wrapper.orderByDesc(Video::getCreateTime).orderByDesc(Video::getId);
        Page<Video> result = videoMapper.selectPage(page, wrapper);
        List<Video> records = pageRecords(result);
        List<MyVideoItemVO> items = new ArrayList<>(records.size());
        for (Video video : records) {
            MyVideoItemVO item = new MyVideoItemVO();
            item.setVideoId(video.getId());
            item.setTitle(normalizeText(video.getTitle()));
            item.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
            item.setStatus(statusOf(video));
            item.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
            item.setViewCount(viewCountOf(video));
            item.setPublishTime(normalizeTime(video.getPublishTime()));
            item.setRejectReason(normalizeText(video.getRejectReason()));
            item.setCreateTime(video.getCreateTime());
            item.setUpdateTime(video.getUpdateTime());
            items.add(item);
        }
        long total = result == null ? 0L : result.getTotal();
        return PageVO.of(items, total, page.getCurrent(), page.getSize());
    }

    /**
     * 公开视频详情：仅已通过且未删除稿件可查。
     */
    public VideoDetailVO getPublicDetail(Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectOne(Wrappers.<Video>lambdaQuery()
                .eq(Video::getId, videoId)
                .eq(Video::getStatus, VideoStatus.APPROVED));
        if (video == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        VideoDetailVO vo = new VideoDetailVO();
        vo.setVideoId(video.getId());
        vo.setTitle(normalizeText(video.getTitle()));
        vo.setIntro(normalizeText(video.getIntro()));
        vo.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
        vo.setCategoryName(resolveCategoryName(video.getCategoryId()));
        vo.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
        vo.setTags(loadTagNames(video.getId()));
        vo.setAuthor(buildAuthors(Collections.singletonList(video.getUserId())).get(video.getUserId()));
        vo.setViewCount(viewCountOf(video));
        vo.setPublishTime(normalizeTime(video.getPublishTime()));
        return vo;
    }

    /**
     * 分页查询指定用户已通过稿件。
     */
    public PageVO<VideoCardVO> listByUser(UserVideoQuery query) {
        UserVideoQuery actual = query == null ? new UserVideoQuery() : query;
        if (actual.getUserId() == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "用户ID不能为空");
        }
        Page<Video> page = actual.toPage();
        LambdaQueryWrapper<Video> wrapper = Wrappers.<Video>lambdaQuery()
                .eq(Video::getUserId, actual.getUserId())
                .eq(Video::getStatus, VideoStatus.APPROVED)
                .orderByDesc(Video::getPublishTime)
                .orderByDesc(Video::getId);
        Page<Video> result = videoMapper.selectPage(page, wrapper);
        List<Video> records = pageRecords(result);
        Map<Long, VideoAuthorVO> authorMap = buildAuthors(collectUserIds(records));
        Map<Long, String> categoryNames = resolveCategoryNames(records);
        List<VideoCardVO> items = new ArrayList<>(records.size());
        for (Video video : records) {
            VideoCardVO item = new VideoCardVO();
            item.setVideoId(video.getId());
            item.setTitle(normalizeText(video.getTitle()));
            item.setCoverUrl(avatarUrlResolver.resolve(video.getCoverPath()));
            item.setCategoryId(video.getCategoryId() == null ? VideoConstants.NO_CATEGORY_ID : video.getCategoryId());
            item.setCategoryName(categoryNames.getOrDefault(video.getCategoryId(), ""));
            item.setViewCount(viewCountOf(video));
            item.setPublishTime(normalizeTime(video.getPublishTime()));
            item.setAuthor(authorMap.get(video.getUserId()));
            items.add(item);
        }
        long total = result == null ? 0L : result.getTotal();
        return PageVO.of(items, total, page.getCurrent(), page.getSize());
    }

    /**
     * 获取预签名播放地址：已通过稿件对非作者增加播放次数；未通过稿件仅作者可预览。
     */
    public PlayUrlVO getPlayUrl(Long currentUserId, Long videoId) {
        if (videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectById(videoId);
        if (video == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        boolean isAuthor = currentUserId != null && Objects.equals(currentUserId, video.getUserId());
        int status = statusOf(video);
        if (status == VideoStatus.APPROVED) {
            if (!isAuthor) {
                videoMapper.incrementViewCount(video.getId());
            }
        } else if (!isAuthor) {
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
            log.warn("生成播放地址失败, videoId={}", videoId, ex);
            throw new BizException(VideoErrorCode.VIDEO_STORAGE_ERROR);
        }
        PlayUrlVO vo = new PlayUrlVO();
        vo.setPlayUrl(playUrl);
        vo.setExpiresInSeconds(expire.getSeconds());
        return vo;
    }

    private Video loadOwnedVideo(Long userId, Long videoId) {
        if (userId == null || videoId == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        Video video = videoMapper.selectOne(Wrappers.<Video>lambdaQuery()
                .eq(Video::getId, videoId)
                .eq(Video::getUserId, userId));
        if (video == null) {
            throw new BizException(VideoErrorCode.VIDEO_NOT_FOUND);
        }
        return video;
    }

    private String resolveResourcePath(Long userId, String fileNo, String scene) {
        CompletedFileVO file = fileApi.getCompletedFile(userId, fileNo, scene);
        String storagePath = file == null ? null : file.getStoragePath();
        String resourcePath = "/" + (storagePath == null ? "" : storagePath);
        if (!ResourcePathValidator.isValid(resourcePath)) {
            throw new BizException(VideoErrorCode.VIDEO_RESOURCE_PATH_INVALID);
        }
        return resourcePath;
    }

    private void replaceTags(Long videoId, List<String> tags) {
        videoTagMapper.delete(Wrappers.<VideoTag>lambdaQuery()
                .eq(VideoTag::getVideoId, videoId));
        if (tags != null && !tags.isEmpty()) {
            insertTags(videoId, tags);
        }
    }

    private void insertTags(Long videoId, List<String> tags) {
        for (String tagName : tags) {
            VideoTag tag = new VideoTag();
            tag.setVideoId(videoId);
            tag.setTagName(tagName);
            videoTagMapper.insert(tag);
        }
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

    private void insertReviewLog(Long videoId, int action, int operatorType, Long operatorId, String reason) {
        VideoReviewLog log = new VideoReviewLog();
        log.setVideoId(videoId);
        log.setAction(action);
        log.setOperatorType(operatorType);
        log.setOperatorId(operatorId);
        log.setReason(reason == null ? "" : reason);
        reviewLogMapper.insert(log);
    }

    private Map<Long, VideoAuthorVO> buildAuthors(Collection<Long> userIds) {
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

    private void validateTitleLength(String title) {
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new BizException(VideoErrorCode.VIDEO_TITLE_TOO_LONG);
        }
    }

    private void validateIntroLength(String intro) {
        if (intro.length() > MAX_INTRO_LENGTH) {
            throw new BizException(VideoErrorCode.VIDEO_INTRO_TOO_LONG);
        }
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
