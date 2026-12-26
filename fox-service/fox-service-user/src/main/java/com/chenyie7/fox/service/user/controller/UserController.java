package com.chenyie7.fox.service.user.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.config.AvatarUrlResolver;
import com.chenyie7.fox.service.user.dto.UpdateProfileRequest;
import com.chenyie7.fox.service.user.entity.User;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import com.chenyie7.fox.service.user.service.UserService;
import com.chenyie7.fox.service.user.vo.UserProfileVO;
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
public class UserController {

    private final UserService userService;

    private final CurrentUserProvider currentUserProvider;

    private final AvatarUrlResolver avatarUrlResolver;

    /**
     * 查看当前登录用户资料。
     */
    @GetMapping("/me")
    public Result<UserProfileVO> getMe() {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(toProfileVO(userService.getProfile(userId)));
    }

    /**
     * 修改当前登录用户资料。
     */
    @PostMapping("/me")
    public Result<UserProfileVO> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(toProfileVO(userService.updateProfile(userId, request)));
    }

    /**
     * 查看他人主页资料。
     */
    @GetMapping("/{id}")
    public Result<UserProfileVO> getUser(@PathVariable Long id) {
        return Result.ok(toProfileVO(userService.getProfile(id)));
    }

    private UserProfileVO toProfileVO(User user) {
        return UserProfileVO.from(user, avatarUrlResolver.resolve(user.getAvatarUrl()));
    }
}
