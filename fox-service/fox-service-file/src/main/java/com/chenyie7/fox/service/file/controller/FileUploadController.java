package com.chenyie7.fox.service.file.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.file.dto.AbortUploadRequest;
import com.chenyie7.fox.service.file.dto.CompleteUploadRequest;
import com.chenyie7.fox.service.file.dto.InitUploadRequest;
import com.chenyie7.fox.service.file.dto.SignPartsRequest;
import com.chenyie7.fox.service.file.service.FileUploadService;
import com.chenyie7.fox.service.file.vo.CompleteUploadVO;
import com.chenyie7.fox.service.file.vo.InitUploadVO;
import com.chenyie7.fox.service.file.vo.SignPartsVO;
import com.chenyie7.fox.service.file.vo.UploadedPartVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文件上传接口：初始化、分片签名、断点续传查询、合并完成与取消。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Tag(name = "文件上传", description = "文件分片直传对象存储：初始化、分片签名、断点续传查询、合并完成与取消，均需用户登录态")
@RestController
@RequestMapping("/api/file/upload")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService fileUploadService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 初始化分片上传。
     */
    @Operation(summary = "初始化分片上传",
            description = "按上传场景校验扩展名与文件大小上限（默认配置：VIDEO_SOURCE 支持 mp4/webm 且最大 50GB，"
                    + "VIDEO_COVER、AVATAR 支持 jpg/jpeg/png/webp 且最大 5MB），fileName 只取文件名部分，size 必须大于 0；"
                    + "分片大小在 5MB 至 5GB 之间按目标分片数自动计算，上传任务默认 24 小时有效。")
    @PostMapping("/init")
    public Result<InitUploadVO> initUpload(@Valid @RequestBody InitUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.initUpload(userId, request));
    }

    /**
     * 获取分片上传地址，可一次签多个分片。
     */
    @Operation(summary = "获取分片上传地址",
            description = "任务必须属于当前用户、处于上传中且未过期；单次最多签名 1000 个分片，分片号必须在 1 到 partCount 之间且不能重复；"
                    + "返回的 PUT 预签名地址默认 15 分钟有效，有效期秒数见 expiresInSeconds。")
    @PostMapping("/sign-parts")
    public Result<SignPartsVO> signParts(@Valid @RequestBody SignPartsRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.signParts(userId, request));
    }

    /**
     * 查询对象存储实际已接收的分片，用于断点续传。
     */
    @Operation(summary = "查询已上传分片",
            description = "任务必须属于当前用户、处于上传中且未过期；返回对象存储实际已接收的分片，按分片号升序排列。")
    @GetMapping("/parts")
    public Result<List<UploadedPartVO>> listParts(
            @Parameter(description = "上传任务业务编号（初始化接口返回的 32 位小写十六进制编号，非数据库主键）",
                    example = "a1b2c3d4e5f6470891a2b3c4d5e6f708", required = true)
            @RequestParam("fileNo") String fileNo) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.listParts(userId, fileNo));
    }

    /**
     * 合并分片完成上传。
     */
    @Operation(summary = "合并分片完成上传",
            description = "幂等：任务已完成时直接返回结果；任务须属于当前用户、处于上传中且未过期；须提交全部分片及与对象存储一致的 ETag"
                    + "（比较时忽略大小写、引号与 W/ 前缀），合并后校验实际文件大小与声明大小一致、文件真实内容类型（读取前 64KB 识别）与扩展名匹配，"
                    + "校验失败任务置为失败；resourcePath 为可入库的相对路径（/{scene}/{yyyy}/{MM}/{fileNo}.{ext}），"
                    + "accessUrl 为默认 2 小时有效的 GET 预签名临时地址。")
    @PostMapping("/complete")
    public Result<CompleteUploadVO> completeUpload(@Valid @RequestBody CompleteUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.completeUpload(userId, request));
    }

    /**
     * 取消上传，清理已传分片。
     */
    @Operation(summary = "取消分片上传",
            description = "幂等：任务已取消时直接返回成功；任务须属于当前用户且处于上传中，已完成或已失败的任务不可取消；"
                    + "取消后清理对象存储已上传分片并将任务置为已取消。")
    @PostMapping("/abort")
    public Result<Void> abortUpload(@Valid @RequestBody AbortUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        fileUploadService.abortUpload(userId, request.getFileNo());
        return Result.ok();
    }
}
