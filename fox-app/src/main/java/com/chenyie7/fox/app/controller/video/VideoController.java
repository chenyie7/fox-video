package com.chenyie7.fox.app.controller.video;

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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "视频", description = "用户端视频稿件管理与公开访问接口：草稿创建、编辑、提交、撤回、删除、我的稿件、公开详情、用户稿件列表与播放地址")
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
    @Operation(summary = "创建视频草稿",
            description = "创建后状态为草稿（0），不传分类时 categoryId 默认为 0；title 最长 100 字、intro 最长 2000 字；"
                    + "coverFileNo、sourceFileNo 为已完成上传的文件编号，对应场景分别为 VIDEO_COVER、VIDEO_SOURCE；"
                    + "标签去首尾空白后去重，不可含控制字符，单个长度与数量上限由系统配置 video.tag.max-length（默认 20 字）、"
                    + "video.tag.max-count（默认 5 个）控制。")
    @PostMapping("/create")
    public Result<VideoCreateVO> create(@Valid @RequestBody VideoCreateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.create(userId, request));
    }

    /**
     * 编辑视频稿件。
     */
    @Operation(summary = "编辑视频稿件",
            description = "仅稿件作者可编辑，已下架（4）稿件不可编辑；title、intro、categoryId 为最终值（覆盖原值），"
                    + "categoryId 不传或传 0 表示未选择分类；coverFileNo、sourceFileNo 不传表示不变，"
                    + "tags 不传（null）表示不变、空列表表示清空（标签规则同创建）；"
                    + "已通过（2）稿件更换视频源时自动转回待审核（1）、清空驳回/下架原因并写入提交流水；带乐观并发校验。")
    @PostMapping("/update")
    public Result<Void> update(@Valid @RequestBody VideoUpdateRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.update(userId, request);
        return Result.ok();
    }

    /**
     * 提交稿件审核。
     */
    @Operation(summary = "提交稿件审核",
            description = "仅稿件作者可操作，仅草稿（0）或已驳回（3）状态可提交，成功后状态变为待审核（1）并写入提交流水；"
                    + "提交前校验标题非空且不超过 100 字、视频源与封面已上传、已选择未删除分类、标签仍符合规则；带乐观并发校验。")
    @PostMapping("/submit")
    public Result<Void> submit(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.submit(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 撤回待审核稿件。
     */
    @Operation(summary = "撤回稿件审核",
            description = "仅稿件作者可操作，仅待审核（1）状态可撤回，成功后状态变为草稿（0）并写入撤回流水；带乐观并发校验。")
    @PostMapping("/withdraw")
    public Result<Void> withdraw(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.withdraw(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 删除本人稿件。
     */
    @Operation(summary = "删除视频稿件",
            description = "仅稿件作者可操作，任意状态均可逻辑删除，同时删除稿件全部标签，审核流水保留不删。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody VideoIdRequest request) {
        Long userId = currentUserProvider.getUserId();
        videoService.delete(userId, request.getVideoId());
        return Result.ok();
    }

    /**
     * 查看我的稿件详情。
     */
    @Operation(summary = "查看我的稿件", description = "仅稿件作者可查看本人稿件任意状态详情。")
    @GetMapping("/my/detail")
    public Result<MyVideoDetailVO> getMyDetail(
            @Parameter(description = "稿件ID", example = "10001", required = true)
            @RequestParam("id") @NotNull Long id) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.getMyDetail(userId, id));
    }

    /**
     * 分页查询我的稿件。
     */
    @Operation(summary = "分页查询我的稿件",
            description = "仅返回当前登录用户本人的稿件，可按状态筛选，按创建时间倒序、ID 倒序排列。")
    @PostMapping("/my/list")
    public Result<PageVO<MyVideoItemVO>> listMy(@Valid @RequestBody MyVideoQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(videoService.listMy(userId, query));
    }

    /**
     * 公开视频详情（免登录）。
     */
    @Operation(summary = "查看公开详情",
            description = "免登录访问；仅已通过（2）且未删除的稿件可查，其他状态返回稿件不存在；作者不存在时降级为「用户已注销」。")
    @SecurityRequirements
    @GetMapping("/detail")
    public Result<VideoDetailVO> getDetail(
            @Parameter(description = "稿件ID", example = "10001", required = true)
            @RequestParam("id") @NotNull Long id) {
        return Result.ok(videoService.getPublicDetail(id));
    }

    /**
     * 分页查询指定用户已通过稿件（免登录）。
     */
    @Operation(summary = "查询用户公开稿件",
            description = "免登录访问；仅返回指定用户已通过（2）且未删除的稿件，按发布时间倒序、ID 倒序排列；作者不存在时降级为「用户已注销」。")
    @SecurityRequirements
    @PostMapping("/user/list")
    public Result<PageVO<VideoCardVO>> listByUser(@Valid @RequestBody UserVideoQuery query) {
        return Result.ok(videoService.listByUser(query));
    }

    /**
     * 获取播放地址（免登录，登录可选）。
     */
    @Operation(summary = "获取播放地址",
            description = "免登录访问，登录可选：未登录（匿名）仅可播放已通过（2）稿件；已登录时，非作者播放已通过稿件会增加播放次数，"
                    + "作者本人预览不增加播放次数；未通过稿件仅作者本人可获取预览地址，其他人（含匿名）返回稿件不存在；"
                    + "返回对象存储预签名播放地址，默认有效期 2 小时；稿件未上传视频源时返回视频源缺失错误。")
    @SecurityRequirements
    @GetMapping("/play-url")
    public Result<PlayUrlVO> getPlayUrl(
            @Parameter(description = "稿件ID", example = "10001", required = true)
            @RequestParam("id") @NotNull Long id) {
        Long currentUserId = optionalCurrentUserProvider.getUserIdOrNull();
        return Result.ok(videoService.getPlayUrl(currentUserId, id));
    }
}
