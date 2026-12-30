package com.chenyie7.fox.admin.controller.menu;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.dto.MenuCreateRequest;
import com.chenyie7.fox.service.admin.dto.MenuUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminMenuService;
import com.chenyie7.fox.service.admin.vo.MenuTreeVO;
import com.chenyie7.fox.service.admin.vo.MenuVO;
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
 * 管理端菜单管理接口。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Tag(name = "菜单管理", description = "管理端菜单与权限点的查询、创建、更新与删除")
@RestController
@RequestMapping("/admin/menu")
@RequiredArgsConstructor
public class MenuController {

    private final AdminMenuService adminMenuService;

    /**
     * 查询完整菜单树。
     */
    @Operation(summary = "查询菜单树", description = "需要权限码：menu:tree。返回完整菜单树（含按钮权限点）。")
    @GetMapping("/tree")
    public Result<List<MenuTreeVO>> tree() {
        return Result.ok(adminMenuService.tree());
    }

    /**
     * 查询菜单详情。
     */
    @Operation(summary = "查询菜单详情", description = "需要权限码：menu:detail。")
    @GetMapping("/detail")
    public Result<MenuVO> detail(@RequestParam @NotNull(message = "菜单ID不能为空")
                                 @Parameter(description = "菜单ID", example = "10001", required = true) Long id) {
        return Result.ok(adminMenuService.detail(id));
    }

    /**
     * 创建菜单。
     */
    @Operation(summary = "创建菜单",
            description = "需要权限码：menu:create。仅超级管理员可执行；parentId 为空或 0 表示根节点，父菜单不能为按钮类型；"
                    + "perms 全局唯一（重复返回业务错误码 A16024）；visible 默认 1、status 默认 1、sortOrder 默认 0。")
    @PostMapping("/create")
    public Result<MenuVO> create(@Valid @RequestBody MenuCreateRequest request) {
        return Result.ok(adminMenuService.create(request));
    }

    /**
     * 更新菜单。
     */
    @Operation(summary = "更新菜单",
            description = "需要权限码：menu:update。仅超级管理员可执行；字段为 null 不修改，path、component、icon、perms 传空串表示清空；"
                    + "父菜单不能是自身、子菜单或按钮类型；perms 全局唯一。")
    @PostMapping("/update")
    public Result<MenuVO> update(@Valid @RequestBody MenuUpdateRequest request) {
        return Result.ok(adminMenuService.update(request));
    }

    /**
     * 删除菜单。
     */
    @Operation(summary = "删除菜单", description = "需要权限码：menu:delete。仅超级管理员可执行；存在子菜单时不可删除；删除时同步清理角色菜单关联并刷新受影响管理员鉴权缓存。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody IdRequest request) {
        adminMenuService.delete(request.getId());
        return Result.ok();
    }
}
