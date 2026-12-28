package com.chenyie7.fox.service.video.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.video.dto.MyVideoQuery;
import com.chenyie7.fox.service.video.dto.UserVideoQuery;
import com.chenyie7.fox.service.video.dto.VideoCreateRequest;
import com.chenyie7.fox.service.video.dto.VideoIdRequest;
import com.chenyie7.fox.service.video.dto.VideoUpdateRequest;
import com.chenyie7.fox.service.video.security.OptionalCurrentUserProvider;
import com.chenyie7.fox.service.video.service.VideoService;
import com.chenyie7.fox.service.video.vo.MyVideoDetailVO;
import com.chenyie7.fox.service.video.vo.MyVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import com.chenyie7.fox.service.video.vo.VideoCardVO;
import com.chenyie7.fox.service.video.vo.VideoCreateVO;
import com.chenyie7.fox.service.video.vo.VideoDetailVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端视频稿件与公开访问接口。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@RestController
@RequestMapping("/api/video")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;

    private final CurrentUserProvider currentUserProvider;

    private final OptionalCurrentUserProvider optionalCurrentUserProvider;

    /**
     * 创建视频草稿。
     */
    @PostMapping("/create")
    public Result<VideoCreateVO> create(@Valid @RequestBody VideoCreateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.create(userId, request));
    }

    /**
     * 编辑视频稿件。
     */
    @PostMapping("/update")
    public Result<Void> update(@Valid @RequestBody VideoUpdateRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.update(userId, request);
        return Result.ok();
    }

    /**
     * 提交稿件审核。
     */
    @PostMapping("/submit")
    public Result<Void> submit(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.submit(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 撤回待审核稿件。
     */
    @PostMapping("/withdraw")
    public Result<Void> withdraw(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.withdraw(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 删除本人稿件。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.delete(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 查看我的稿件详情。
     */
    @GetMapping("/my/detail")
    public Result<MyVideoDetailVO> getMyDetail(
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.getMyDetail(userId, id));
    }

    /**
     * 分页查询我的稿件。
     */
    @PostMapping("/my/list")
    public Result<PageVO<MyVideoItemVO>> listMy(@Valid @RequestBody MyVideoQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.listMy(userId, query));
    }

    /**
     * 公开视频详情（免登录）。
     */
    @GetMapping("/detail")
    public Result<VideoDetailVO> getDetail(
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        return Result.ok(videoService.getPublicDetail(id));
    }

    /**
     * 分页查询指定用户已通过稿件（免登录）。
     */
    @PostMapping("/user/list")
    public Result<PageVO<VideoCardVO>> listByUser(@Valid @RequestBody UserVideoQuery query) {
        return Result.ok(videoService.listByUser(query));
    }

    /**
     * 获取播放地址（免登录，登录可选）。
     */
    @GetMapping("/play-url")
    public Result<PlayUrlVO> getPlayUrl(
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        Long currentUserId = optionalCurrentUserProvider.getUserIdOrNull();
        return Result.ok(videoService.getPlayUrl(currentUserId, id));
    }
}
