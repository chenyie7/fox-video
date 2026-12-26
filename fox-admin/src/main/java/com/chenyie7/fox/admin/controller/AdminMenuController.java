package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.admin.dto.IdRequest;
import com.chenyie7.fox.service.admin.dto.MenuCreateRequest;
import com.chenyie7.fox.service.admin.dto.MenuUpdateRequest;
import com.chenyie7.fox.service.admin.service.AdminMenuService;
import com.chenyie7.fox.service.admin.vo.MenuTreeVO;
import com.chenyie7.fox.service.admin.vo.MenuVO;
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
@RestController
@RequestMapping("/admin/menu")
@RequiredArgsConstructor
public class AdminMenuController {

    private final AdminMenuService adminMenuService;

    /**
     * 查询完整菜单树。
     */
    @GetMapping("/tree")
    public Result<List<MenuTreeVO>> tree() {
        return Result.ok(adminMenuService.tree());
    }

    /**
     * 查询菜单详情。
     */
    @GetMapping("/detail")
    public Result<MenuVO> detail(@RequestParam @NotNull(message = "菜单ID不能为空") Long id) {
        return Result.ok(adminMenuService.detail(id));
    }

    /**
     * 创建菜单。
     */
    @PostMapping("/create")
    public Result<MenuVO> create(@Valid @RequestBody MenuCreateRequest request) {
        return Result.ok(adminMenuService.create(request));
    }

    /**
     * 更新菜单。
     */
    @PostMapping("/update")
    public Result<MenuVO> update(@Valid @RequestBody MenuUpdateRequest request) {
        return Result.ok(adminMenuService.update(request));
    }

    /**
     * 删除菜单。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody IdRequest request) {
        adminMenuService.delete(request.getId());
        return Result.ok();
    }
}
