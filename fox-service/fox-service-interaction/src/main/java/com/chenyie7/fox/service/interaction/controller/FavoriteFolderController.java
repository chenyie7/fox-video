package com.chenyie7.fox.service.interaction.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.dto.FolderCreateRequest;
import com.chenyie7.fox.service.interaction.dto.FolderDeleteRequest;
import com.chenyie7.fox.service.interaction.dto.FolderSortRequest;
import com.chenyie7.fox.service.interaction.dto.FolderUpdateRequest;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.vo.FavoriteFolderVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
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
 * 收藏夹接口。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@RestController
@RequestMapping("/api/favorite/folder")
@RequiredArgsConstructor
public class FavoriteFolderController {

    private final FavoriteFolderService favoriteFolderService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 当前用户的收藏夹列表，按排序值升序；带目标参数时每项返回 containsTarget。
     */
    @GetMapping("/list")
    public Result<List<FavoriteFolderVO>> list(@RequestParam(required = false) String targetType,
                                               @RequestParam(required = false) Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.listFolders(userId, targetType, targetId));
    }

    /**
     * 新建收藏夹。
     */
    @PostMapping("/create")
    public Result<FavoriteFolderVO> create(@Valid @RequestBody FolderCreateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.createFolder(userId, request));
    }

    /**
     * 修改收藏夹，只更新非空字段。
     */
    @PostMapping("/update")
    public Result<FavoriteFolderVO> update(@Valid @RequestBody FolderUpdateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.updateFolder(userId, request));
    }

    /**
     * 删除自建收藏夹。
     */
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody FolderDeleteRequest request) {
        Long userId = currentUserProvider.getUserId();
        favoriteFolderService.deleteFolder(userId, request.getFolderId());
        return Result.ok();
    }

    /**
     * 收藏夹排序，传入全部收藏夹 ID 的完整顺序。
     */
    @PostMapping("/sort")
    public Result<List<FavoriteFolderVO>> sort(@RequestBody FolderSortRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.sortFolders(userId, request));
    }

    /**
     * 指定用户的公开收藏夹列表。
     */
    @GetMapping("/public/list")
    public Result<List<FavoriteFolderVO>> publicList(
            @RequestParam @NotNull(message = "用户ID不能为空") Long userId) {
        Long currentUserId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.listPublicFolders(currentUserId, userId));
    }
}
