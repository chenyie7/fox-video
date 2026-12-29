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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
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
@Tag(name = "收藏", description = "收藏目标、取消收藏、收藏状态与收藏夹内容查询，均需用户登录态")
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
    @Operation(summary = "收藏目标",
            description = "重复收藏幂等；缺省或空 folderIds 时放入默认收藏夹（首次访问自动创建），"
                    + "指定 folderIds 时须均为当前用户自建收藏夹，否则返回 A14001；"
                    + "目标类型目前仅支持 VIDEO，目标须存在且可收藏，否则返回 A14007；"
                    + "单个收藏夹内容上限 1000 条，超出返回 A14005；folderIds 最多 20 个。")
    @PostMapping("/add")
    public Result<FavoriteStatusVO> add(@Valid @RequestBody FavoriteAddRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.addFavorite(userId, request));
    }

    /**
     * 取消收藏，缺省或空 folderIds 时从全部收藏夹移除。
     */
    @Operation(summary = "取消收藏",
            description = "幂等：未收藏时直接返回当前状态；传 folderIds 时只从指定收藏夹移除（须均为当前用户自建收藏夹，否则返回 A14001），"
                    + "缺省或为空时从全部收藏夹移除；不校验目标是否存在。")
    @PostMapping("/remove")
    public Result<FavoriteStatusVO> remove(@Valid @RequestBody FavoriteRemoveRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.removeFavorite(userId, request));
    }

    /**
     * 查询当前用户对目标的收藏状态。
     */
    @Operation(summary = "查询收藏状态",
            description = "返回当前用户是否收藏、收藏数（按收藏用户去重）及包含该目标的收藏夹 ID 列表；"
                    + "目标类型目前仅支持 VIDEO，不支持时返回 A14006。")
    @GetMapping("/status")
    public Result<FavoriteStatusVO> status(
            @Parameter(description = "收藏目标类型枚举名，目前仅支持 VIDEO（视频）", example = "VIDEO", required = true)
            @RequestParam @NotBlank(message = "收藏目标类型不能为空") String targetType,
            @Parameter(description = "收藏目标 ID", example = "10001", required = true)
            @RequestParam @NotNull(message = "收藏目标ID不能为空") Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteService.getStatus(userId, targetType, targetId));
    }

    /**
     * 收藏夹内容分页，按收藏时间倒序。
     */
    @Operation(summary = "查询收藏夹内容",
            description = "按收藏时间倒序分页；当前用户可查看自己的任意收藏夹，他人仅可查看 PUBLIC 公开收藏夹，否则返回 A14001；"
                    + "收藏夹不存在时返回 A14001。")
    @GetMapping("/item/list")
    public Result<FavoriteItemPageVO> itemList(@Valid @ParameterObject FavoriteItemQuery query) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.listFolderItems(userId, query));
    }
}
