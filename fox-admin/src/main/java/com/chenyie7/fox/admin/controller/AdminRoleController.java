package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.dto.RoleAssignMenuRequest;
import com.chenyie7.fox.service.admin.dto.RoleCreateRequest;
import com.chenyie7.fox.service.admin.dto.RoleUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminRoleService;
import com.chenyie7.fox.service.admin.vo.RoleDetailVO;
import com.chenyie7.fox.service.admin.vo.RoleVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端角色管理接口。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@RestController
@RequestMapping("/admin/role")
@RequiredArgsConstructor
public class AdminRoleController {

    private final AdminRoleService adminRoleService;

    /**
     * 查询全部角色。
     */
    @GetMapping("/list")
    public Result<List<RoleVO>> list() {
        return Result.ok(adminRoleService.list());
    }

    /**
     * 查询角色详情。
     */
    @GetMapping("/detail")
    public Result<RoleDetailVO> detail(@RequestParam @NotNull(message = "角色ID不能为空") Long id) {
        return Result.ok(adminRoleService.detail(id));
    }

    /**
     * 创建角色。
     */
    @PostMapping("/create")
    public Result<RoleVO> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.ok(adminRoleService.create(request));
    }

    /**
     * 更新角色。
     */
    @PostMapping("/update")
    public Result<RoleVO> update(@Valid @RequestBody RoleUpdateRequest request) {
        return Result.ok(adminRoleService.update(request));
    }

    /**
     * 删除角色。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody IdRequest request) {
        adminRoleService.delete(request.getId());
        return Result.ok();
    }

    /**
     * 给角色分配菜单。
     */
    @PostMapping("/assign-menu")
    public Result<Void> assignMenu(@Valid @RequestBody RoleAssignMenuRequest request) {
        adminRoleService.assignMenu(request);
        return Result.ok();
    }

    /**
     * 启用角色。
     */
    @PostMapping("/enable")
    public Result<Void> enable(@Valid @RequestBody IdRequest request) {
        adminRoleService.enable(request.getId());
        return Result.ok();
    }

    /**
     * 禁用角色。
     */
    @PostMapping("/disable")
    public Result<Void> disable(@Valid @RequestBody IdRequest request) {
        adminRoleService.disable(request.getId());
        return Result.ok();
    }
}
