package com.chenyie7.fox.service.user.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.user.service.UserService;
import com.chenyie7.fox.service.user.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户资料接口。
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户资料", description = "用户资料查看与修改")
public class UserController {

    private final UserService userService;

    private final CurrentUserProvider currentUserProvider;

    private final AvatarUrlResolver avatarUrlResolver;

    /**
     * 查看当前登录用户资料。
     */
    @GetMapping("/me")
    @Operation(summary = "查看个人资料",
            description = "用户不存在或被禁用时返回业务错误；头像地址为 base-url 拼接后的完整访问地址，无有效头像时为空串")
    public Result<UserProfileVO> getMe() {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(toProfileVO(userService.getProfile(userId)));
    }

    /**
     * 修改当前登录用户资料。
     */
    @PostMapping("/me")
    @Operation(summary = "修改个人资料",
            description = "字段为空表示不修改，仅更新非空字段；昵称去除首尾空白；头像需传相对路径（以 / 开头，"
                    + "仅允许字母、数字、._~-/，不能包含 .. 或 //），返回的头像地址为 base-url 拼接后的完整访问地址"
                    + "（无有效头像时为空串）；用户不存在或被禁用时返回业务错误")
    public Result<UserProfileVO> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(toProfileVO(userService.updateProfile(userId, request)));
    }

    /**
     * 查看他人主页资料。
     */
    @GetMapping("/{id}")
    @Operation(summary = "查看用户主页",
            description = "用户不存在或被禁用时返回业务错误；头像地址为 base-url 拼接后的完整访问地址，无有效头像时为空串")
    public Result<UserProfileVO> getUser(
            @Parameter(description = "用户 ID", example = "10001", required = true)
            @PathVariable Long id) {
        return Result.ok(toProfileVO(userService.getProfile(id)));
    }

    private UserProfileVO toProfileVO(User user) {
        return UserProfileVO.from(user, avatarUrlResolver.resolve(user.getAvatarUrl()));
    }
}
