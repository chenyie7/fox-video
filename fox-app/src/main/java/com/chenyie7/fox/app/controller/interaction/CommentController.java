package com.chenyie7.fox.app.controller.interaction;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.interaction.dto.DeleteCommentRequest;
import com.chenyie7.fox.service.interaction.dto.PublishCommentRequest;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentQuery;
import com.chenyie7.fox.service.interaction.dto.ReplyCommentRequest;
import com.chenyie7.fox.service.interaction.dto.RootCommentQuery;
import com.chenyie7.fox.service.interaction.service.CommentService;
import com.chenyie7.fox.service.interaction.vo.ReplyCommentVO;
import com.chenyie7.fox.service.interaction.vo.RootCommentVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端评论接口。
 */
@Tag(name = "评论", description = "视频两级评论：发表一级评论、回复、删除与分页查询，均需用户登录态")
@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 发表一级评论。
     */
    @Operation(summary = "发表一级评论",
            description = "内容去除首尾空白后不能为空，最大长度由系统配置 comment.content.max-length 控制（默认 1000 字）；"
                    + "目标视频须存在且可评论（已过审、未下架/删除），否则返回 A14202；评论层级固定为两级。")
    @PostMapping("/publish")
    public Result<RootCommentVO> publish(@Valid @RequestBody PublishCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(commentService.publish(userId, request));
    }

    /**
     * 回复一级评论或楼中楼里的某条回复。
     */
    @Operation(summary = "回复评论",
            description = "评论层级固定为两级：replyToId 为空时直接回复一级评论，非空时回复同一楼内的二级回复；"
                    + "内容去除首尾空白后不能为空，最大长度由系统配置 comment.content.max-length 控制（默认 1000 字）；"
                    + "一级评论及 replyToId 指向的回复须存在且未删除，且 replyToId 必须属于 rootId 所在楼，否则返回 A14201；"
                    + "目标视频须可评论（已过审、未下架/删除），否则返回 A14202。")
    @PostMapping("/reply")
    public Result<ReplyCommentVO> reply(@Valid @RequestBody ReplyCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(commentService.reply(userId, request));
    }

    /**
     * 删除评论（作者本人或视频 UP 主，幂等）。
     */
    @Operation(summary = "删除评论",
            description = "仅评论作者本人或视频 UP 主可删除，否则返回 A14203；幂等：重复删除直接返回成功；"
                    + "删除一级评论会连带逻辑删除其下全部回复，删除二级回复仅逻辑删除该回复并扣减一级评论回复数，"
                    + "仍有未删除子回复的已删除回复作为占位保留展示。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody DeleteCommentRequest request) {
        Long userId = currentUserProvider.getUserId();
        commentService.delete(userId, request.getCommentId());
        return Result.ok();
    }

    /**
     * 分页查询视频下一级评论。
     */
    @Operation(summary = "查询一级评论",
            description = "按创建时间倒序分页；仅返回未删除的一级评论，每楼附带未删除回复数及该楼前 2 条可见回复预览（按时间正序）；"
                    + "可见回复包含仍有未删除子回复的已删除占位。")
    @GetMapping("/root/list")
    public Result<PageVO<RootCommentVO>> listRoots(@Valid @ParameterObject RootCommentQuery query) {
        return Result.ok(commentService.listRoots(query));
    }

    /**
     * 分页查询某楼楼中楼回复。
     */
    @Operation(summary = "查询楼中楼回复",
            description = "按创建时间正序分页；一级评论须存在且未删除，否则返回 A14201；"
                    + "已删除回复仅在仍有未删除子回复时作为占位展示（content 为 null、deleted 为 true）。")
    @GetMapping("/reply/list")
    public Result<PageVO<ReplyCommentVO>> listReplies(@Valid @ParameterObject ReplyCommentQuery query) {
        return Result.ok(commentService.listReplies(query));
    }
}
