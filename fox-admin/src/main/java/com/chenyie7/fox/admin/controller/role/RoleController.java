package com.chenyie7.fox.admin.controller.role;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.dto.RoleAssignMenuRequest;
import com.chenyie7.fox.service.admin.dto.RoleCreateRequest;
import com.chenyie7.fox.service.admin.dto.RoleUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminRoleService;
import com.chenyie7.fox.service.admin.vo.RoleDetailVO;
import com.chenyie7.fox.service.admin.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "角色管理", description = "管理端角色与角色菜单分配的查询、创建、更新、删除及启停")
@RestController
@RequestMapping("/admin/role")
@RequiredArgsConstructor
public class RoleController {

    private final AdminRoleService adminRoleService;

    /**
     * 查询全部角色。
     */
    @Operation(summary = "查询全部角色", description = "需要权限码：role:list。返回全部角色（含禁用），按 sortOrder、id 升序。")
    @GetMapping("/list")
    public Result<List<RoleVO>> list() {
        return Result.ok(adminRoleService.list());
    }

    /**
     * 查询角色详情。
     */
    @Operation(summary = "查询角色详情", description = "需要权限码：role:detail。包含角色已分配的菜单 ID 列表（升序去重）。")
    @GetMapping("/detail")
    public Result<RoleDetailVO> detail(@RequestParam @NotNull(message = "角色ID不能为空")
                                       @Parameter(description = "角色ID", example = "10001", required = true) Long id) {
        return Result.ok(adminRoleService.detail(id));
    }

    /**
     * 创建角色。
     */
    @Operation(summary = "创建角色",
            description = "需要权限码：role:create。角色编码须为小写字母或数字开头，可含下划线、短横线，"
                    + "全局唯一（super_admin 保留，重复返回业务错误码 A16011）；新角色默认启用且非内置，dataScope 默认 ALL；"
                    + "非超级管理员只能授予自己已拥有的权限菜单。")
    @PostMapping("/create")
    public Result<RoleVO> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.ok(adminRoleService.create(request));
    }

    /**
     * 更新角色。
     */
    @Operation(summary = "更新角色",
            description = "需要权限码：role:update。内置角色（含 super_admin）不可修改；字段为 null 不修改，"
                    + "description 传空串表示清空；传 menuIds 时全量覆盖角色菜单；变更后清理角色相关鉴权缓存。")
    @PostMapping("/update")
    public Result<RoleVO> update(@Valid @RequestBody RoleUpdateRequest request) {
        return Result.ok(adminRoleService.update(request));
    }

    /**
     * 删除角色。
     */
    @Operation(summary = "删除角色",
            description = "需要权限码：role:delete。内置角色不可删除；已分配给管理员的角色不可删除（业务错误码 A16013）；"
                    + "删除时同步清理角色菜单关联与鉴权缓存。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody IdRequest request) {
        adminRoleService.delete(request.getId());
        return Result.ok();
    }

    /**
     * 给角色分配菜单。
     */
    @Operation(summary = "分配角色菜单",
            description = "需要权限码：role:assign-menu。仅非内置角色可分配；全量覆盖角色已有菜单；"
                    + "非超级管理员只能授予自己已拥有的权限；变更后清理角色相关鉴权缓存。")
    @PostMapping("/assign-menu")
    public Result<Void> assignMenu(@Valid @RequestBody RoleAssignMenuRequest request) {
        adminRoleService.assignMenu(request);
        return Result.ok();
    }

    /**
     * 启用角色。
     */
    @Operation(summary = "启用角色", description = "需要权限码：role:enable。内置角色不可启用或禁用；启用后清理角色相关鉴权缓存。")
    @PostMapping("/enable")
    public Result<Void> enable(@Valid @RequestBody IdRequest request) {
        adminRoleService.enable(request.getId());
        return Result.ok();
    }

    /**
     * 禁用角色。
     */
    @Operation(summary = "禁用角色", description = "需要权限码：role:disable。内置角色不可启用或禁用；禁用后清理角色相关鉴权缓存，关联管理员的权限将不再生效。")
    @PostMapping("/disable")
    public Result<Void> disable(@Valid @RequestBody IdRequest request) {
        adminRoleService.disable(request.getId());
        return Result.ok();
    }
}
