package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.service.AdminAuthInfoService;
import com.chenyie7.fox.service.admin.vo.AdminMeVO;
import com.chenyie7.fox.service.admin.vo.MenuRouteVO;
import com.chenyie7.fox.service.auth.dto.AdminLoginRequest;
import com.chenyie7.fox.service.auth.service.AdminAuthService;
import com.chenyie7.fox.service.auth.vo.AdminLoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "管理员认证", description = "管理端登录、退出与当前管理员信息")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    private final AdminAuthInfoService adminAuthInfoService;

    @PostMapping("/login")
    @Operation(summary = "登录管理端",
            description = "用户名或密码错误统一返回登录失败；账号被禁用时拒绝登录；登录成功后更新最近登录时间")
    @SecurityRequirements
    public Result<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request) {
        return Result.ok(adminAuthService.login(request));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出登录", description = "仅需管理员登录")
    public Result<Void> logout() {
        adminAuthService.logout();
        return Result.ok();
    }

    /**
     * 当前管理员资料、角色码与权限码。
     */
    @GetMapping("/me")
    @Operation(summary = "查询当前管理员",
            description = "仅需管理员登录；返回当前管理员资料、角色码与权限码列表，无角色或权限时返回空数组；"
                    + "头像地址为 base-url 拼接后的完整访问地址，无有效头像时为空串")
    public Result<AdminMeVO> me() {
        return Result.ok(adminAuthInfoService.getMe());
    }

    /**
     * 当前管理员可见菜单路由树。
     */
    @GetMapping("/menus")
    @Operation(summary = "查询菜单路由",
            description = "仅需管理员登录；超管返回全部启用且可见的目录/菜单，其余管理员按启用角色关联过滤；"
                    + "无可见菜单时返回空数组")
    public Result<List<MenuRouteVO>> menus() {
        return Result.ok(adminAuthInfoService.getMenus());
    }
}
