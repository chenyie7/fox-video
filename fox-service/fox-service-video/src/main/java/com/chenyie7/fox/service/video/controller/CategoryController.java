package com.chenyie7.fox.service.video.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.video.service.CategoryService;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端视频分类接口（免登录）。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Tag(name = "视频分类", description = "用户端视频分类查询接口")
@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 查询全部未删除分类。
     */
    @Operation(summary = "查询分类列表", description = "免登录访问；仅返回未删除分类，按排序值升序、ID 升序排列。")
    @SecurityRequirements
    @GetMapping("/list")
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.list());
    }
}
