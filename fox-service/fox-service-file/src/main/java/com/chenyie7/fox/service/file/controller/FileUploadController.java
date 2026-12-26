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
@RestController
@RequestMapping("/api/file/upload")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileUploadService fileUploadService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 初始化分片上传。
     */
    @PostMapping("/init")
    public Result<InitUploadVO> initUpload(@Valid @RequestBody InitUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.initUpload(userId, request));
    }

    /**
     * 获取分片上传地址，可一次签多个分片。
     */
    @PostMapping("/sign-parts")
    public Result<SignPartsVO> signParts(@Valid @RequestBody SignPartsRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.signParts(userId, request));
    }

    /**
     * 查询 MinIO 实际已接收的分片，用于断点续传。
     */
    @GetMapping("/parts")
    public Result<List<UploadedPartVO>> listParts(@RequestParam("fileNo") String fileNo) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.listParts(userId, fileNo));
    }

    /**
     * 合并分片完成上传。
     */
    @PostMapping("/complete")
    public Result<CompleteUploadVO> completeUpload(@Valid @RequestBody CompleteUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(fileUploadService.completeUpload(userId, request));
    }

    /**
     * 取消上传，清理已传分片。
     */
    @PostMapping("/abort")
    public Result<Void> abortUpload(@Valid @RequestBody AbortUploadRequest request) {
        Long userId = currentUserProvider.getUserId();
        fileUploadService.abortUpload(userId, request.getFileNo());
        return Result.ok();
    }
}
