package com.chenyie7.fox.service.interaction.like.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.like.dto.LikeRequest;
import com.chenyie7.fox.service.interaction.like.service.LikeService;
import com.chenyie7.fox.service.interaction.like.vo.LikeStatusVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点赞接口：点赞、取消点赞与状态查询。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@RestController
@RequestMapping("/api/like")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 点赞。
     */
    @PostMapping("/like")
    public Result<LikeStatusVO> like(@Valid @RequestBody LikeRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.like(userId, request.getTargetType(), request.getTargetId()));
    }

    /**
     * 取消点赞。
     */
    @PostMapping("/unlike")
    public Result<LikeStatusVO> unlike(@Valid @RequestBody LikeRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.unlike(userId, request.getTargetType(), request.getTargetId()));
    }

    /**
     * 查询当前用户对目标的点赞状态与点赞数。
     */
    @GetMapping("/status")
    public Result<LikeStatusVO> status(
            @RequestParam("targetType") @NotBlank(message = "目标类型不能为空") String targetType,
            @RequestParam("targetId") @NotNull(message = "目标 ID 不能为空")
            @Positive(message = "目标 ID 必须为正数") Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.status(userId, targetType, targetId));
    }
}
