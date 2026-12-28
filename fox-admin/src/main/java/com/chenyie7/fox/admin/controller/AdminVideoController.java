package com.chenyie7.fox.admin.controller;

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
@RestController
@RequestMapping("/admin/video")
@RequiredArgsConstructor
public class AdminVideoController {

    private final AdminVideoService adminVideoService;

    private final CurrentAdminProvider currentAdminProvider;

    /**
     * 分页查询视频稿件列表。
     */
    @PostMapping("/list")
    public Result<PageVO<AdminVideoItemVO>> list(@Valid @RequestBody AdminVideoQuery query) {
        return Result.ok(adminVideoService.list(query));
    }

    /**
     * 查询视频稿件详情（含审核流水）。
     */
    @GetMapping("/detail")
    public Result<AdminVideoDetailVO> detail(
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        return Result.ok(adminVideoService.detail(id));
    }

    /**
     * 获取任意状态稿件播放地址。
     */
    @GetMapping("/play-url")
    public Result<PlayUrlVO> getPlayUrl(
            @RequestParam("id") @NotNull(message = "稿件ID不能为空") Long id) {
        return Result.ok(adminVideoService.getPlayUrl(id));
    }

    /**
     * 审核通过。
     */
    @PostMapping("/approve")
    public Result<Void> approve(@Valid @RequestBody VideoApproveRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.approve(adminId, request.getVideoId(), request.getVersion());
        return Result.ok();
    }

    /**
     * 审核驳回。
     */
    @PostMapping("/reject")
    public Result<Void> reject(@Valid @RequestBody VideoRejectRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.reject(adminId, request.getVideoId(), request.getVersion(), request.getReason());
        return Result.ok();
    }

    /**
     * 视频下架。
     */
    @PostMapping("/takedown")
    public Result<Void> takedown(@Valid @RequestBody VideoTakedownRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.takedown(adminId, request.getVideoId(), request.getVersion(), request.getReason());
        return Result.ok();
    }

    /**
     * 恢复上架。
     */
    @PostMapping("/relist")
    public Result<Void> relist(@Valid @RequestBody VideoRelistRequest request) {
        Long adminId = currentAdminProvider.getAdminId();
        adminVideoService.relist(adminId, request.getVideoId(), request.getVersion());
        return Result.ok();
    }
}
