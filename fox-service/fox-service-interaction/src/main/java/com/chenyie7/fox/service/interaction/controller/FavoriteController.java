package com.chenyie7.fox.service.interaction.controller;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.dto.FavoriteAddRequest;
import com.chenyie7.fox.service.interaction.dto.FavoriteItemQuery;
import com.chenyie7.fox.service.interaction.dto.FavoriteRemoveRequest;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.service.FavoriteService;
import com.chenyie7.fox.service.interaction.vo.FavoriteItemPageVO;
import com.chenyie7.fox.service.interaction.vo.FavoriteStatusVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 收藏操作与收藏夹内容接口。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@RestController
@RequestMapping("/api/favorite")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;

    private final FavoriteFolderService favoriteFolderService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 收藏目标到指定收藏夹，缺省放入默认收藏夹。
     */
    @PostMapping("/add")
    public Result<FavoriteStatusVO> add(@Valid @RequestBody FavoriteAddRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.addFavorite(userId, request));
    }

    /**
     * 取消收藏，缺省或空 folderIds 时从全部收藏夹移除。
     */
    @PostMapping("/remove")
    public Result<FavoriteStatusVO> remove(@Valid @RequestBody FavoriteRemoveRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.removeFavorite(userId, request));
    }

    /**
     * 查询当前用户对目标的收藏状态。
     */
    @GetMapping("/status")
    public Result<FavoriteStatusVO> status(
            @RequestParam @NotBlank(message = "收藏目标类型不能为空") String targetType,
            @RequestParam @NotNull(message = "收藏目标ID不能为空") Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.getStatus(userId, targetType, targetId));
    }

    /**
     * 收藏夹内容分页，按收藏时间倒序。
     */
    @GetMapping("/item/list")
    public Result<FavoriteItemPageVO> itemList(@Valid FavoriteItemQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.listFolderItems(userId, query));
    }
}
