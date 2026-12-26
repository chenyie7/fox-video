package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.service.AdminAuthInfoService;
import com.chenyie7.fox.service.admin.vo.AdminMeVO;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.service.AdminAuthService;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端认证与当前管理员接口。
 */
@RestController
@RequestMapping("/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    private final AdminAuthInfoService adminAuthInfoService;

    @PostMapping("/login")
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request) {
        return Result.ok(adminAuthService.login(request));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        adminAuthService.logout();
        return Result.ok();
    }

    /**
     * 当前管理员资料、角色码与权限码。
     */
    @GetMapping("/me")
    public Result<AdminMeVO> me() {
        return Result.ok(adminAuthInfoService.getMe());
    }

    /**
     * 当前管理员可见菜单路由树。
     */
    @GetMapping("/menus")
    public Result<List<MenuRouteVO>> menus() {
        return Result.ok(adminAuthInfoService.getMenus());
    }
}
