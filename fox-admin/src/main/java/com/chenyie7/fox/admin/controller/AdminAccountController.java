package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.dto.AdminAccountQuery;
import com.chenyie7.fox.service.admin.dto.AdminAssignRoleRequest;
import com.chenyie7.fox.service.admin.dto.AdminCreateRequest;
import com.chenyie7.fox.service.admin.dto.AdminResetPasswordRequest;
import com.chenyie7.fox.service.admin.dto.AdminUpdateRequest;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.service.AdminAccountService;
import com.chenyie7.fox.service.admin.vo.AccountVO;
import com.chenyie7.fox.service.admin.vo.PageVO;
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
@RestController
@RequestMapping("/admin/account")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    /**
     * 分页查询管理员列表。
     */
    @PostMapping("/list")
    public Result<PageVO<AccountVO>> list(@Valid @RequestBody AdminAccountQuery query) {
        return Result.ok(adminAccountService.list(query));
    }

    /**
     * 查询管理员详情。
     */
    @GetMapping("/detail")
    public Result<AccountVO> detail(@RequestParam @NotNull(message = "管理员ID不能为空") Long id) {
        return Result.ok(adminAccountService.detail(id));
    }

    /**
     * 创建管理员。
     */
    @PostMapping("/create")
    public Result<AccountVO> create(@Valid @RequestBody AdminCreateRequest request) {
        return Result.ok(adminAccountService.create(request));
    }

    /**
     * 更新管理员资料。
     */
    @PostMapping("/update")
    public Result<AccountVO> update(@Valid @RequestBody AdminUpdateRequest request) {
        return Result.ok(adminAccountService.update(request));
    }

    /**
     * 启用管理员。
     */
    @PostMapping("/enable")
    public Result<Void> enable(@Valid @RequestBody IdRequest request) {
        adminAccountService.enable(request.getId());
        return Result.ok();
    }

    /**
     * 禁用管理员。
     */
    @PostMapping("/disable")
    public Result<Void> disable(@Valid @RequestBody IdRequest request) {
        adminAccountService.disable(request.getId());
        return Result.ok();
    }

    /**
     * 重置管理员密码。
     */
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@Valid @RequestBody AdminResetPasswordRequest request) {
        adminAccountService.resetPassword(request);
        return Result.ok();
    }

    /**
     * 给管理员分配角色。
     */
    @PostMapping("/assign-role")
    public Result<Void> assignRole(@Valid @RequestBody AdminAssignRoleRequest request) {
        adminAccountService.assignRole(request);
        return Result.ok();
    }
}
