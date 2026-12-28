package com.chenyie7.fox.admin.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.video.dto.CategoryCreateRequest;
import com.chenyie7.fox.service.video.dto.CategoryIdRequest;
import com.chenyie7.fox.service.video.dto.CategoryUpdateRequest;
import com.chenyie7.fox.service.video.service.CategoryService;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端视频分类管理接口。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@RestController
@RequestMapping("/admin/category")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    /**
     * 查询全部未删除分类。
     */
    @GetMapping("/list")
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.list());
    }

    /**
     * 创建分类。
     */
    @PostMapping("/create")
    public Result<CategoryVO> create(@Valid @RequestBody CategoryCreateRequest request) {
        return Result.ok(categoryService.create(request));
    }

    /**
     * 更新分类。
     */
    @PostMapping("/update")
    public Result<CategoryVO> update(@Valid @RequestBody CategoryUpdateRequest request) {
        return Result.ok(categoryService.update(request));
    }

    /**
     * 删除分类。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody CategoryIdRequest request) {
        categoryService.delete(request.getId());
        return Result.ok();
    }
}
