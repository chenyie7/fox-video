package com.chenyie7.fox.app.controller.interaction;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.service.interaction.dto.FolderCreateRequest;
import com.chenyie7.fox.service.interaction.dto.FolderDeleteRequest;
import com.chenyie7.fox.service.interaction.dto.FolderSortRequest;
import com.chenyie7.fox.service.interaction.dto.FolderUpdateRequest;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.interaction.service.FavoriteFolderService;
import com.chenyie7.fox.service.interaction.vo.FavoriteFolderVO;
import com.chenyie7.fox.service.user.security.CurrentUserProvider;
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
 * 收藏夹接口。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Tag(name = "收藏夹", description = "收藏夹列表、新建、修改、删除、排序与公开收藏夹查询，均需用户登录态")
@RestController
@RequestMapping("/api/favorite/folder")
@RequiredArgsConstructor
public class FavoriteFolderController {

    private final FavoriteFolderService favoriteFolderService;

    private final CurrentUserProvider currentUserProvider;

    /**
     * 当前用户的收藏夹列表，按排序值升序；带目标参数时每项返回 containsTarget。
     */
    @Operation(summary = "查询收藏夹列表",
            description = "按排序值升序返回当前用户全部收藏夹（含默认收藏夹，首次访问自动创建）；"
                    + "targetType 与 targetId 必须同时传入或同时不传，同时传入时每项返回 containsTarget；"
                    + "targetType 仅支持 VIDEO（区分大小写），非法取值返回 A10000。")
    @GetMapping("/list")
    public Result<List<FavoriteFolderVO>> list(
            @Parameter(description = "收藏目标类型：VIDEO（视频），区分大小写，须与 targetId 同时传入",
                    example = "VIDEO", required = false)
            @RequestParam(required = false) FavoriteTargetTypeEnum targetType,
            @Parameter(description = "收藏目标 ID，须与 targetType 同时传入", example = "10001", required = false)
            @RequestParam(required = false) Long targetId) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.listFolders(userId, targetType, targetId));
    }

    /**
     * 新建收藏夹。
     */
    @Operation(summary = "新建收藏夹",
            description = "名称去除首尾空白后 1-30 字且同一用户下不可重复（重复返回 A14003）；可见性缺省为 PRIVATE；"
                    + "每个用户收藏夹上限 20 个（含默认收藏夹），超出返回 A14002；新收藏夹排在最后。")
    @PostMapping("/create")
    public Result<FavoriteFolderVO> create(@Valid @RequestBody FolderCreateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.createFolder(userId, request));
    }

    /**
     * 修改收藏夹，只更新非空字段。
     */
    @Operation(summary = "修改收藏夹",
            description = "只更新请求中的非空字段；收藏夹须属于当前用户，否则返回 A14001；"
                    + "名称去除首尾空白后 1-30 字，与其他收藏夹重名时返回 A14003。")
    @PostMapping("/update")
    public Result<FavoriteFolderVO> update(@Valid @RequestBody FolderUpdateRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.updateFolder(userId, request));
    }

    /**
     * 删除自建收藏夹。
     */
    @Operation(summary = "删除收藏夹",
            description = "仅可删除当前用户的自建收藏夹，不存在或不属于当前用户返回 A14001；默认收藏夹不可删除（A14004）；"
                    + "删除时连带逻辑删除收藏夹内全部收藏明细，不搬移到其他收藏夹。")
    @PostMapping("/delete")
    public Result<Void> delete(@Valid @RequestBody FolderDeleteRequest request) {
        Long userId = currentUserProvider.getUserId();
        favoriteFolderService.deleteFolder(userId, request.getFolderId());
        return Result.ok();
    }

    /**
     * 收藏夹排序，传入全部收藏夹 ID 的完整顺序。
     */
    @Operation(summary = "排序收藏夹",
            description = "folderIds 必须恰好包含当前用户的全部收藏夹（含默认收藏夹）且不重复，数量 1-20；"
                    + "按列表顺序从 0 开始重设排序值，列表为空、有重复或与现有收藏夹集合不一致时返回 A14008；返回重排后的收藏夹列表。")
    @PostMapping("/sort")
    public Result<List<FavoriteFolderVO>> sort(@Valid @RequestBody FolderSortRequest request) {
        Long userId = currentUserProvider.getUserId();
        return Result.ok(favoriteFolderService.sortFolders(userId, request));
    }

    /**
     * 指定用户的公开收藏夹列表。
     */
    @Operation(summary = "查询公开收藏夹",
            description = "按排序值升序返回指定用户的 PUBLIC 公开收藏夹，不返回 PRIVATE 私密收藏夹。")
    @GetMapping("/public/list")
    public Result<List<FavoriteFolderVO>> publicList(
            @Parameter(description = "目标用户 ID", example = "10001", required = true)
            @RequestParam @NotNull Long userId) {
        return Result.ok(favoriteFolderService.listPublicFolders(userId));
    }
}
