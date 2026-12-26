package com.chenyie7.fox.service.interaction.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.dto.DeleteCommentRequest;
import com.chenyie7.fox.service.interaction.dto.PublishCommentRequest;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentQuery;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentRequest;
import com.chenyie7.fox.service.interaction.dto.RootCommentQuery;
import com.chenyie7.fox.service.interaction.service.CommentService;
import com.chenyie7.fox.service.interaction.vo.PageVO;
import com.chenyie7.fox.service.interaction.vo.ReplyCommentVO;
import com.chenyie7.fox.service.interaction.vo.RootCommentVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端评论接口。
 */
@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 发表一级评论。
     */
    @PostMapping("/publish")
    public Result<RootCommentVO> publish(@Valid @RequestBody PublishCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(commentService.publish(userId, request));
    }

    /**
     * 回复一级评论或楼中楼里的某条回复。
     */
    @PostMapping("/reply")
    public Result<ReplyCommentVO> reply(@Valid @RequestBody ReplyCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(commentService.reply(userId, request));
    }

    /**
     * 删除评论（作者本人或视频 UP 主，幂等）。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody DeleteCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        commentService.delete(userId, request.getCommentId());
        return Result.ok();
    }

    /**
     * 分页查询视频下一级评论。
     */
    @GetMapping("/root/list")
    public Result<PageVO<RootCommentVO>> listRoots(@Valid RootCommentQuery query) {
        return Result.ok(commentService.listRoots(query));
    }

    /**
     * 分页查询某楼楼中楼回复。
     */
    @GetMapping("/reply/list")
    public Result<PageVO<ReplyCommentVO>> listReplies(@Valid ReplyCommentQuery query) {
        return Result.ok(commentService.listReplies(query));
    }
}
