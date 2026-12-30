package com.chenyie7.fox.admin.controller.video;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.admin.security.CurrentAdminProvider;
import com.chenyie7.fox.service.video.dto.AdminVideoQuery;
import com.chenyie7.fox.service.video.dto.VideoApproveRequest;
import com.chenyie7.fox.service.video.dto.VideoRejectRequest;
import com.chenyie7.fox.service.video.dto.VideoRelistRequest;
import com.chenyie7.fox.service.video.dto.VideoTakedownRequest;
import com.chenyie7.fox.service.video.service.AdminVideoService;
import com.chenyie7.fox.service.video.vo.AdminVideoDetailVO;
import com.chenyie7.fox.service.video.vo.AdminVideoItemVO;
import com.chenyie7.fox.service.video.vo.PlayUrlVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
 * 管理端视频审核接口。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Tag(name = "视频审核", description = "管理端视频稿件审核接口：列表、详情、播放地址、审核通过、驳回、下架与恢复上架，均需管理员登录及对应权限码")
@RestController
@RequestMapping("/admin/video")
@RequiredArgsConstructor
public class VideoController {

    private final AdminVideoService adminVideoService;

    private final CurrentAdminProvider currentAdminProvider;

    /**
     * 分页查询视频稿件列表。
     */
    @Operation(summary = "分页查询稿件",
            description = "需要权限码：video:list；查询未删除稿件，可按状态、分类 ID、作者用户 ID 筛选，按创建时间倒序、ID 倒序排列。")
    @PostMapping("/list")
    public Result<PageVO<AdminVideoItemVO>> list(@Valid @RequestBody AdminVideoQuery query) {
        return Result.ok(adminVideoService.list(query));
    }

    /**
     * 查询视频稿件详情（含审核流水）。
     */
    @Operation(summary = "查看稿件详情",
            description = "需要权限码：video:detail；可查任意未删除状态稿件，返回审核流水（按创建时间升序、ID 升序排列）。")
    @GetMapping("/detail")
    public Result<AdminVideoDetailVO> detail(
            @Parameter(description = "稿件ID", example = "10001", required = true)
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        return Result.ok(adminVideoService.detail(id));
    }

    /**
     * 获取任意状态稿件播放地址。
     */
    @Operation(summary = "获取播放地址",
            description = "需要权限码：video:play-url；可获取任意未删除状态稿件的预签名播放地址，不增加播放次数、不写审核流水。")
    @GetMapping("/play-url")
    public Result<PlayUrlVO> getPlayUrl(
            @Parameter(description = "稿件ID", example = "10001", required = true)
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        return Result.ok(adminVideoService.getPlayUrl(id));
    }

    /**
     * 审核通过。
     */
    @Operation(summary = "审核通过稿件",
            description = "需要权限码：video:approve；仅待审核（1）稿件可操作，成功后状态变为已通过（2）、更新发布时间为当前时间并清空驳回/下架原因，"
                    + "写入通过流水；version 为乐观并发版本号，与当前版本不一致时返回版本冲突错误。")
    @PostMapping("/approve")
    public Result<Void> approve(@Valid @RequestBody VideoApproveRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.approve(adminId, request.getVideoId(), request.getVersion());
        return Result.ok();
    }

    /**
     * 审核驳回。
     */
    @Operation(summary = "审核驳回稿件",
            description = "需要权限码：video:reject；仅待审核（1）稿件可操作，驳回理由不能为空且不超过 500 字，"
                    + "成功后状态变为已驳回（3）并记录驳回理由，写入驳回流水；version 为乐观并发版本号，与当前版本不一致时返回版本冲突错误。")
    @PostMapping("/reject")
    public Result<Void> reject(@Valid @RequestBody VideoRejectRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.reject(adminId, request.getVideoId(), request.getVersion(), request.getReason());
        return Result.ok();
    }

    /**
     * 视频下架。
     */
    @Operation(summary = "下架视频稿件",
            description = "需要权限码：video:takedown；仅已通过（2）稿件可操作，下架原因不能为空且不超过 500 字，"
                    + "成功后状态变为已下架（4）、记录下架原因并保持原发布时间，写入下架流水；version 为乐观并发版本号，与当前版本不一致时返回版本冲突错误。")
    @PostMapping("/takedown")
    public Result<Void> takedown(@Valid @RequestBody VideoTakedownRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.takedown(adminId, request.getVideoId(), request.getVersion(), request.getReason());
        return Result.ok();
    }

    /**
     * 恢复上架。
     */
    @Operation(summary = "恢复上架稿件",
            description = "需要权限码：video:relist；仅已下架（4）稿件可操作，成功后状态恢复为已通过（2）、清空驳回/下架原因并保持原发布时间，"
                    + "写入恢复上架流水；version 为乐观并发版本号，与当前版本不一致时返回版本冲突错误。")
    @PostMapping("/relist")
    public Result<Void> relist(@Valid @RequestBody VideoRelistRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.relist(adminId, request.getVideoId(), request.getVersion());
        return Result.ok();
    }
}
