package com.chenyie7.fox.admin.controller.category;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.video.dto.CategoryCreateRequest;
import com.chenyie7.fox.service.video.dto.CategoryIdRequest;
import com.chenyie7.fox.service.video.dto.CategoryUpdateRequest;
import com.chenyie7.fox.service.video.service.CategoryService;
import com.chenyie7.fox.service.video.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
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
 * 管理端视频分类管理接口。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Tag(name = "分类管理", description = "管理端视频分类管理接口，均需管理员登录及对应权限码")
@RestController
@RequestMapping("/admin/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 查询全部未删除分类。
     */
    @Operation(summary = "查询分类列表",
            description = "需要权限码：category:list；仅返回未删除分类，按排序值升序、ID 升序排列。")
    @GetMapping("/list")
    public Result<List<CategoryVO>> list() {
        return Result.ok(categoryService.list());
    }

    /**
     * 创建分类。
     */
    @Operation(summary = "创建视频分类",
            description = "需要权限码：category:create；分类名称去首尾空白后不能为空且不超过 50 字，未删除分类内唯一（并发重复由唯一索引兜底）；"
                    + "sortOrder 未传默认 0。")
    @PostMapping("/create")
    public Result<CategoryVO> create(@Valid @RequestBody CategoryCreateRequest request) {
        return Result.ok(categoryService.create(request));
    }

    /**
     * 更新分类。
     */
    @Operation(summary = "更新视频分类",
            description = "需要权限码：category:update；分类须存在且未删除；分类名称去首尾空白后不能为空且不超过 50 字，"
                    + "未删除分类内唯一（排除自身）；sortOrder 未传默认重置为 0。")
    @PostMapping("/update")
    public Result<CategoryVO> update(@Valid @RequestBody CategoryUpdateRequest request) {
        return Result.ok(categoryService.update(request));
    }

    /**
     * 删除分类。
     */
    @Operation(summary = "删除视频分类",
            description = "需要权限码：category:delete；逻辑删除分类，不影响已有视频引用，历史视频仍可展示该分类名称。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody CategoryIdRequest request) {
        categoryService.delete(request.getId());
        return Result.ok();
    }
}
