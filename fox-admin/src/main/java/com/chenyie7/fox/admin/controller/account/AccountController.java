package com.chenyie7.fox.admin.controller.account;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.query.PageVO;
import com.chenyie7.fox.service.admin.dto.AdminAccountQuery;
import com.chenyie7.fox.service.admin.dto.AdminAssignRoleRequest;
import com.chenyie7.fox.service.admin.dto.AdminCreateRequest;
import com.chenyie7.fox.service.admin.dto.AdminResetPasswordRequest;
import com.chenyie7.fox.service.admin.dto.AdminUpdateRequest;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.service.AdminAccountService;
import com.chenyie7.fox.service.admin.vo.AccountVO;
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
 * 管理端管理员账号管理接口。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Tag(name = "管理员账号", description = "管理端管理员账号的查询、创建、更新、启停、重置密码与角色分配")
@RestController
@RequestMapping("/admin/account")
@RequiredArgsConstructor
public class AccountController {

    private final AdminAccountService adminAccountService;

    /**
     * 分页查询管理员列表。
     */
    @Operation(summary = "分页查询管理员", description = "需要权限码：account:list。keyword 按用户名或昵称前缀匹配。")
    @PostMapping("/list")
    public Result<PageVO<AccountVO>> list(@Valid @RequestBody AdminAccountQuery query) {
        return Result.ok(adminAccountService.list(query));
    }

    /**
     * 查询管理员详情。
     */
    @Operation(summary = "查询管理员详情", description = "需要权限码：account:detail。非超级管理员不能查看超级管理员账号。")
    @GetMapping("/detail")
    public Result<AccountVO> detail(@RequestParam @NotNull(message = "管理员ID不能为空")
                                    @Parameter(description = "管理员ID", example = "10001", required = true) Long id) {
        return Result.ok(adminAccountService.detail(id));
    }

    /**
     * 创建管理员。
     */
    @Operation(summary = "创建管理员",
            description = "需要权限码：account:create。新管理员默认启用；用户名重复返回业务错误码 A16004；"
                    + "非超级管理员不能分配超级管理员角色，也不能分配包含未拥有权限的角色。")
    @PostMapping("/create")
    public Result<AccountVO> create(@Valid @RequestBody AdminCreateRequest request) {
        return Result.ok(adminAccountService.create(request));
    }

    /**
     * 更新管理员资料。
     */
    @Operation(summary = "更新管理员资料",
            description = "需要权限码：account:update。仅更新传入的 nickname、avatarUrl，为 null 时不修改；"
                    + "非超级管理员不能修改超级管理员账号。")
    @PostMapping("/update")
    public Result<AccountVO> update(@Valid @RequestBody AdminUpdateRequest request) {
        return Result.ok(adminAccountService.update(request));
    }

    /**
     * 启用管理员。
     */
    @Operation(summary = "启用管理员", description = "需要权限码：account:enable。启用后清理该管理员鉴权缓存；非超级管理员不能操作超级管理员账号。")
    @PostMapping("/enable")
    public Result<Void> enable(@Valid @RequestBody IdRequest request) {
        adminAccountService.enable(request.getId());
        return Result.ok();
    }

    /**
     * 禁用管理员。
     */
    @Operation(summary = "禁用管理员", description = "需要权限码：account:disable。不能禁用自己，也不能禁用最后一个启用的超级管理员；禁用后清理鉴权缓存并踢下线。")
    @PostMapping("/disable")
    public Result<Void> disable(@Valid @RequestBody IdRequest request) {
        adminAccountService.disable(request.getId());
        return Result.ok();
    }

    /**
     * 重置管理员密码。
     */
    @Operation(summary = "重置管理员密码", description = "需要权限码：account:reset-password。非超级管理员不能重置超级管理员账号密码；重置不会踢下线已登录会话。")
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody AdminResetPasswordRequest request) {
        adminAccountService.resetPassword(request);
        return Result.ok();
    }

    /**
     * 给管理员分配角色。
     */
    @Operation(summary = "分配管理员角色",
            description = "需要权限码：account:assign-role。全量覆盖管理员已有角色；"
                    + "非超级管理员不能修改自己的角色分配，不能分配超级管理员角色或包含未拥有权限的角色，"
                    + "且不能移除最后一个启用的超级管理员；变更后清理鉴权缓存。")
    @PostMapping("/assign-role")
    public Result<Void> assignRole(@Valid @RequestBody AdminAssignRoleRequest request) {
        adminAccountService.assignRole(request);
        return Result.ok();
    }
}
