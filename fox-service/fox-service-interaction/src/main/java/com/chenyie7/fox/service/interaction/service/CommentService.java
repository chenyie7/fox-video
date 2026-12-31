package com.chenyie7.fox.service.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import com.chenyie7.fox.service.config.service.SystemConfigService;
import com.chenyie7.fox.service.interaction.api.CommentTargetResolver;
import com.chenyie7.fox.service.interaction.dto.PublishCommentRequest;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentQuery;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentRequest;
import com.chenyie7.fox.service.interaction.dto.RootCommentQuery;
import com.chenyie7.fox.service.interaction.entity.Comment;
import com.chenyie7.fox.service.interaction.exception.CommentErrorCodeEnum;
import com.chenyie7.fox.service.interaction.mapper.CommentMapper;
import com.chenyie7.fox.service.interaction.vo.ReplyCommentVO;
import com.chenyie7.fox.service.interaction.vo.RootCommentVO;
import com.chenyie7.fox.service.user.api.UserBrief;
import com.chenyie7.fox.service.user.api.UserQueryApi;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 评论服务：两级评论发表、回复、删除、分页列表及占位逻辑。
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private static final int PREVIEW_REPLY_LIMIT = 2;

    private static final String DELETED_USER_NICKNAME = "已注销用户";

    private static final String EMPTY_AVATAR_URL = "";

    private final CommentMapper commentMapper;

    private final UserQueryApi userQueryApi;

    private final ObjectProvider<CommentTargetResolver> targetResolverProvider;

    private final SystemConfigService systemConfigService;

    /**
     * 发表一级评论。
     */
    @Transactional(rollbackFor = Exception.class)
    public RootCommentVO publish(Long currentUserId, PublishCommentRequest request) {
        if (request == null || request.getVideoId() == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        String content = normalizeContent(request.getContent());
        Long ownerId = resolveCommentableOwnerId(request.getVideoId());
        if (ownerId == null) {
            throw new BizException(CommentErrorCodeEnum.TARGET_NOT_FOUND);
        }
        Comment comment = new Comment();
        comment.setVideoId(request.getVideoId());
        comment.setUserId(currentUserId);
        comment.setContent(content);
        comment.setReplyCount(0L);
        comment.setDeleted(false);
        commentMapper.insert(comment);
        Map<Long, UserBrief> users = loadUsers(Collections.singletonList(currentUserId));
        return toRootCommentVO(comment, Collections.emptyList(), users);
    }

    /**
     * 回复一级评论或楼中楼里的某条回复，回复层级永远两层。
     */
    @Transactional(rollbackFor = Exception.class)
    public ReplyCommentVO reply(Long currentUserId, ReplyCommentRequest request) {
        if (request == null || request.getRootId() == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        String content = normalizeContent(request.getContent());
        Long rootId = request.getRootId();
        Comment lockedRoot = commentMapper.selectRootForUpdate(rootId);
        if (lockedRoot == null || Boolean.TRUE.equals(lockedRoot.getDeleted())) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        Long ownerId = resolveCommentableOwnerId(lockedRoot.getVideoId());
        if (ownerId == null) {
            throw new BizException(CommentErrorCodeEnum.TARGET_NOT_FOUND);
        }
        Comment target = null;
        Long replyToId = request.getReplyToId();
        if (replyToId != null) {
            target = commentMapper.selectReplyForUpdate(replyToId);
            if (target == null || Boolean.TRUE.equals(target.getDeleted())
                    || target.getRootId() == null || !rootId.equals(target.getRootId())) {
                throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
            }
        }
        Comment reply = new Comment();
        reply.setVideoId(lockedRoot.getVideoId());
        reply.setUserId(currentUserId);
        reply.setRootId(rootId);
        if (target != null) {
            reply.setReplyToId(target.getId());
            reply.setReplyToUserId(target.getUserId());
        }
        reply.setContent(content);
        reply.setReplyCount(0L);
        reply.setDeleted(false);
        commentMapper.insert(reply);
        commentMapper.incrementRootReplyCount(rootId);

        Set<Long> userIds = new LinkedHashSet<>();
        addIfNotNull(userIds, currentUserId);
        addIfNotNull(userIds, reply.getReplyToUserId());
        Map<Long, UserBrief> users = loadUsers(userIds);
        return toReplyCommentVO(reply, users);
    }

    /**
     * 删除评论：作者本人或视频 UP 主可删，重复删除幂等。
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long currentUserId, Long commentId) {
        if (commentId == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        Comment comment = commentMapper.selectByIdIncludingDeleted(commentId);
        if (comment == null) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        if (!isAuthor(currentUserId, comment) && !isVideoOwner(currentUserId, comment.getVideoId())) {
            throw new BizException(CommentErrorCodeEnum.NO_PERMISSION);
        }
        if (Boolean.TRUE.equals(comment.getDeleted())) {
            return;
        }
        if (comment.getRootId() == null) {
            deleteRoot(commentId);
            return;
        }
        deleteReply(comment);
    }

    /**
     * 分页查询视频下一级评论（倒序），每楼带回复数和前 2 条可见回复预览。
     */
    public PageVO<RootCommentVO> listRoots(RootCommentQuery query) {
        if (query == null || query.getVideoId() == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        Page<Comment> page = query.toPage();
        Page<Comment> result = commentMapper.selectRootPage(page, query.getVideoId());
        List<Comment> roots = nullSafeRecords(result);
        long total = result == null ? 0L : result.getTotal();
        List<Long> rootIds = new ArrayList<>();
        for (Comment root : roots) {
            if (root != null && root.getId() != null) {
                rootIds.add(root.getId());
            }
        }
        Map<Long, List<Comment>> previewsByRoot = loadPreviewReplies(rootIds);
        Set<Long> userIds = new LinkedHashSet<>();
        for (Comment root : roots) {
            if (root != null) {
                addIfNotNull(userIds, root.getUserId());
            }
        }
        for (List<Comment> previews : previewsByRoot.values()) {
            for (Comment preview : previews) {
                addIfNotNull(userIds, preview.getUserId());
                addIfNotNull(userIds, preview.getReplyToUserId());
            }
        }
        Map<Long, UserBrief> users = loadUsers(userIds);
        List<RootCommentVO> records = new ArrayList<>(roots.size());
        for (Comment root : roots) {
            if (root == null) {
                continue;
            }
            List<Comment> previews = root.getId() == null
                    ? Collections.emptyList()
                    : previewsByRoot.getOrDefault(root.getId(), Collections.emptyList());
            records.add(toRootCommentVO(root, previews, users));
        }
        return PageVO.of(records, total, page.getCurrent(), page.getSize());
    }

    /**
     * 分页查询某楼可见回复（正序，含已删除占位）。
     */
    public PageVO<ReplyCommentVO> listReplies(ReplyCommentQuery query) {
        if (query == null || query.getRootId() == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        Comment root = commentMapper.selectLiveRootById(query.getRootId());
        if (root == null) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        Page<Comment> page = query.toPage();
        Page<Comment> result = commentMapper.selectReplyPage(page, query.getRootId());
        List<Comment> replies = nullSafeRecords(result);
        long total = result == null ? 0L : result.getTotal();
        Set<Long> userIds = new LinkedHashSet<>();
        for (Comment reply : replies) {
            if (reply != null) {
                addIfNotNull(userIds, reply.getUserId());
                addIfNotNull(userIds, reply.getReplyToUserId());
            }
        }
        Map<Long, UserBrief> users = loadUsers(userIds);
        List<ReplyCommentVO> records = new ArrayList<>(replies.size());
        for (Comment reply : replies) {
            if (reply != null) {
                records.add(toReplyCommentVO(reply, users));
            }
        }
        return PageVO.of(records, total, page.getCurrent(), page.getSize());
    }

    private void deleteRoot(Long commentId) {
        Comment locked = commentMapper.selectRootForUpdate(commentId);
        if (locked == null) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        if (Boolean.TRUE.equals(locked.getDeleted())) {
            return;
        }
        commentMapper.deleteRootWithReplies(commentId);
    }

    private void deleteReply(Comment comment) {
        Long rootId = comment.getRootId();
        Comment lockedRoot = commentMapper.selectRootForUpdate(rootId);
        if (lockedRoot == null) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        if (Boolean.TRUE.equals(lockedRoot.getDeleted())) {
            return;
        }
        Comment lockedReply = commentMapper.selectReplyForUpdate(comment.getId());
        if (lockedReply == null) {
            throw new BizException(CommentErrorCodeEnum.COMMENT_NOT_FOUND);
        }
        if (Boolean.TRUE.equals(lockedReply.getDeleted())) {
            return;
        }
        int deleted = commentMapper.deleteReply(comment.getId());
        if (deleted > 0) {
            commentMapper.decrementRootReplyCount(rootId);
        }
    }

    private boolean isAuthor(Long currentUserId, Comment comment) {
        return currentUserId != null && currentUserId.equals(comment.getUserId());
    }

    private boolean isVideoOwner(Long currentUserId, Long videoId) {
        if (currentUserId == null || videoId == null) {
            return false;
        }
        CommentTargetResolver resolver = targetResolverProvider.getIfAvailable();
        if (resolver == null) {
            return false;
        }
        Long ownerId = resolver.findOwnerId(videoId);
        return currentUserId.equals(ownerId);
    }

    private Long resolveCommentableOwnerId(Long videoId) {
        CommentTargetResolver resolver = targetResolverProvider.getIfAvailable();
        if (resolver == null) {
            return null;
        }
        return resolver.resolveCommentableOwnerId(videoId);
    }

    private String normalizeContent(String content) {
        if (content == null) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        String trimmed = content.trim();
        if (trimmed.isEmpty()) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        int maxLength = systemConfigService.getInt(SystemConfigKeyEnum.COMMENT_CONTENT_MAX_LENGTH);
        if (trimmed.length() > maxLength) {
            throw new BizException(CommonErrorCodeEnum.BAD_REQUEST);
        }
        return trimmed;
    }

    private Map<Long, List<Comment>> loadPreviewReplies(List<Long> rootIds) {
        if (rootIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Comment> previews = commentMapper.selectPreviewReplies(rootIds, PREVIEW_REPLY_LIMIT);
        if (previews == null || previews.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, List<Comment>> previewsByRoot = new HashMap<>();
        for (Comment preview : previews) {
            if (preview == null || preview.getRootId() == null) {
                continue;
            }
            previewsByRoot.computeIfAbsent(preview.getRootId(), key -> new ArrayList<>()).add(preview);
        }
        return previewsByRoot;
    }

    private Map<Long, UserBrief> loadUsers(Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, UserBrief> users = userQueryApi.batchGetByIds(userIds);
        return users == null ? Collections.emptyMap() : users;
    }

    private RootCommentVO toRootCommentVO(Comment comment, List<Comment> previews, Map<Long, UserBrief> users) {
        RootCommentVO vo = new RootCommentVO();
        vo.setCommentId(toIdString(comment.getId()));
        vo.setUserId(publicUserId(comment.getUserId(), users));
        vo.setNickname(displayNickname(comment.getUserId(), users));
        vo.setAvatarUrl(displayAvatarUrl(comment.getUserId(), users));
        vo.setContent(comment.getContent());
        vo.setCreateTime(comment.getCreateTime());
        vo.setReplyCount(comment.getReplyCount() == null ? 0L : comment.getReplyCount());
        List<ReplyCommentVO> previewVOs = new ArrayList<>(previews.size());
        for (Comment preview : previews) {
            if (preview != null) {
                previewVOs.add(toReplyCommentVO(preview, users));
            }
        }
        vo.setPreviewReplies(previewVOs);
        return vo;
    }

    private ReplyCommentVO toReplyCommentVO(Comment comment, Map<Long, UserBrief> users) {
        ReplyCommentVO vo = new ReplyCommentVO();
        vo.setCommentId(toIdString(comment.getId()));
        vo.setRootId(toIdString(comment.getRootId()));
        vo.setReplyToId(toIdString(comment.getReplyToId()));
        vo.setUserId(publicUserId(comment.getUserId(), users));
        vo.setNickname(displayNickname(comment.getUserId(), users));
        vo.setAvatarUrl(displayAvatarUrl(comment.getUserId(), users));
        boolean deleted = Boolean.TRUE.equals(comment.getDeleted());
        vo.setDeleted(deleted);
        vo.setContent(deleted ? null : comment.getContent());
        Long replyToUserId = comment.getReplyToUserId();
        if (replyToUserId == null) {
            vo.setReplyToUserId(null);
            vo.setReplyToNickname(null);
        } else {
            vo.setReplyToUserId(publicUserId(replyToUserId, users));
            vo.setReplyToNickname(displayNickname(replyToUserId, users));
        }
        vo.setCreateTime(comment.getCreateTime());
        return vo;
    }

    private static String publicUserId(Long userId, Map<Long, UserBrief> users) {
        if (userId == null) {
            return null;
        }
        UserBrief brief = users.get(userId);
        if (brief == null || brief.getUid() == null) {
            return null;
        }
        return String.valueOf(brief.getUid());
    }

    private static String displayNickname(Long userId, Map<Long, UserBrief> users) {
        UserBrief brief = userId == null ? null : users.get(userId);
        if (brief == null) {
            return DELETED_USER_NICKNAME;
        }
        return brief.getNickname();
    }

    private static String displayAvatarUrl(Long userId, Map<Long, UserBrief> users) {
        UserBrief brief = userId == null ? null : users.get(userId);
        if (brief == null || brief.getAvatarUrl() == null) {
            return EMPTY_AVATAR_URL;
        }
        return brief.getAvatarUrl();
    }

    private static String toIdString(Long id) {
        return id == null ? null : String.valueOf(id);
    }

    private static void addIfNotNull(Set<Long> ids, Long id) {
        if (id != null) {
            ids.add(id);
        }
    }

    private static List<Comment> nullSafeRecords(Page<Comment> page) {
        if (page == null || page.getRecords() == null) {
            return Collections.emptyList();
        }
        return page.getRecords();
    }
}
