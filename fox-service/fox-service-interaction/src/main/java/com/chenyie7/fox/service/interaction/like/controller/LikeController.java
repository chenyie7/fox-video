package com.chenyie7.fox.service.interaction.like.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.like.dto.LikeRequest;
import com.chenyie7.fox.service.interaction.like.service.LikeService;
import com.chenyie7.fox.service.interaction.like.vo.LikeStatusVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "点赞", description = "目标点赞、取消点赞与点赞状态查询，均需用户登录态")
@RestController
@RequestMapping("/api/like")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 点赞。
     */
    @Operation(summary = "点赞",
            description = "幂等：重复点赞不会重复计数；目标类型目前仅支持 VIDEO（忽略首尾空白与大小写，不支持时返回 A14001）；"
                    + "目标须存在且可点赞，否则返回 A14002。")
    @PostMapping("/like")
    public Result<LikeStatusVO> like(@Valid @RequestBody LikeRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.like(userId, request.getTargetType(), request.getTargetId()));
    }

    /**
     * 取消点赞。
     */
    @Operation(summary = "取消点赞",
            description = "幂等：未点赞时重复取消仍返回成功；不校验目标是否存在或可点赞，下架后仍可取消；"
                    + "目标类型目前仅支持 VIDEO（忽略首尾空白与大小写），不支持时返回 A14001。")
    @PostMapping("/unlike")
    public Result<LikeStatusVO> unlike(@Valid @RequestBody LikeRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.unlike(userId, request.getTargetType(), request.getTargetId()));
    }

    /**
     * 查询当前用户对目标的点赞状态与点赞数。
     */
    @Operation(summary = "查询点赞状态",
            description = "返回当前用户是否已点赞及目标点赞数（最小为 0）；目标类型目前仅支持 VIDEO（忽略首尾空白与大小写），"
                    + "不支持时返回 A14001；目标 ID 须为正数。")
    @GetMapping("/status")
    public Result<LikeStatusVO> status(
            @Parameter(description = "目标类型枚举名，目前仅支持 VIDEO（视频），忽略首尾空白与大小写",
                    example = "VIDEO", required = true)
            @RequestParam("targetType") @NotBlank(message = "目标类型不能为空") String targetType,
            @Parameter(description = "目标 ID，须为正数", example = "10001", required = true)
            @RequestParam("targetId") @NotNull(message = "目标 ID 不能为空")
            @Positive(message = "目标 ID 必须为正数") Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(likeService.status(userId, targetType, targetId));
    }
}
