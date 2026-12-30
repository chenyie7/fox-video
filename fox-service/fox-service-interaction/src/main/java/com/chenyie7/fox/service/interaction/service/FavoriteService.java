package com.chenyie7.fox.service.interaction.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.interaction.dto.FavoriteAddRequest;
import com.chenyie7.fox.service.interaction.dto.FavoriteRemoveRequest;
import com.chenyie7.fox.service.interaction.entity.FavoriteFolder;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
import com.chenyie7.fox.service.interaction.exception.FavoriteErrorCode;
import com.chenyie7.fox.service.interaction.mapper.FavoriteFolderMapper;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.vo.FavoriteStatusVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 收藏操作服务：收藏、取消收藏与收藏状态查询。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Service
@RequiredArgsConstructor
public class FavoriteService {

    private static final int MAX_FOLDER_ITEM_COUNT = 1000;

    private final FavoriteFolderMapper folderMapper;

    private final FavoriteItemMapper itemMapper;

    private final FavoriteFolderService folderService;

    private final FavoriteCountService countService;

    private final FavoriteTargetValidatorRegistry validatorRegistry;

    private final SnowflakeId snowflakeId;

    /**
     * 收藏目标到指定收藏夹，未传收藏夹时放入默认收藏夹；重复收藏幂等。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStatusVO addFavorite(Long userId, FavoriteAddRequest request) {
        FavoriteTargetType type = resolveTargetType(request == null ? null : request.getTargetType());
        Long targetId = requireTargetId(request == null ? null : request.getTargetId());
        if (!validatorRegistry.isFavoritable(type, targetId)) {
            throw new BizException(FavoriteErrorCode.TARGET_NOT_FOUND);
        }
        FavoriteFolder defaultFolder = folderService.ensureDefaultFolder(userId);
        List<Long> folderIds = resolveAddFolderIds(request.getFolderIds(), defaultFolder);
        List<FavoriteFolder> lockedFolders = lockAndValidateFolders(userId, folderIds);
        Set<Long> existingFolderIds = new HashSet<>(nullSafeIds(
                itemMapper.selectFolderIdsByUserAndTarget(userId, type.getCode(), targetId)));
        for (FavoriteFolder folder : lockedFolders) {
            if (!existingFolderIds.contains(folder.getId())
                    && itemMapper.countByFolder(folder.getId()) >= MAX_FOLDER_ITEM_COUNT) {
                throw new BizException(FavoriteErrorCode.FOLDER_ITEM_LIMIT_EXCEEDED);
            }
        }
        for (FavoriteFolder folder : lockedFolders) {
            if (!existingFolderIds.contains(folder.getId())) {
                itemMapper.insertIgnore(snowflakeId.generate(), folder.getId(), userId, type.getCode(), targetId);
            }
        }
        List<Long> remainingFolderIds = nullSafeIds(
                itemMapper.selectFolderIdsByUserAndTarget(userId, type.getCode(), targetId));
        long favoriteCount = itemMapper.countDistinctUsersByTarget(type.getCode(), targetId);
        countService.evictAfterCommit(type, targetId);
        return FavoriteStatusVO.builder()
                .favorited(!remainingFolderIds.isEmpty())
                .favoriteCount(favoriteCount)
                .folderIds(remainingFolderIds)
                .build();
    }

    /**
     * 取消收藏：传 folderIds 只从指定收藏夹移除，缺省或为空时从全部收藏夹移除；幂等且不校验目标是否存在。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStatusVO removeFavorite(Long userId, FavoriteRemoveRequest request) {
        FavoriteTargetType type = resolveTargetType(request == null ? null : request.getTargetType());
        Long targetId = requireTargetId(request == null ? null : request.getTargetId());
        folderService.ensureDefaultFolder(userId);
        List<Long> requestFolderIds = request == null ? null : request.getFolderIds();
        if (requestFolderIds == null || requestFolderIds.isEmpty()) {
            itemMapper.logicalDeleteByUserAndTarget(userId, type.getCode(), targetId);
        } else {
            List<Long> folderIds = normalizeFolderIds(requestFolderIds);
            lockAndValidateFolders(userId, folderIds);
            itemMapper.logicalDeleteByFolderIdsAndTarget(userId, folderIds, type.getCode(), targetId);
        }
        List<Long> remainingFolderIds = nullSafeIds(
                itemMapper.selectFolderIdsByUserAndTarget(userId, type.getCode(), targetId));
        long favoriteCount = itemMapper.countDistinctUsersByTarget(type.getCode(), targetId);
        countService.evictAfterCommit(type, targetId);
        return FavoriteStatusVO.builder()
                .favorited(!remainingFolderIds.isEmpty())
                .favoriteCount(favoriteCount)
                .folderIds(remainingFolderIds)
                .build();
    }

    /**
     * 查询当前用户对目标的收藏状态与收藏数。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteStatusVO getStatus(Long userId, String targetType, Long targetId) {
        FavoriteTargetType type = resolveTargetType(targetType);
        Long resolvedTargetId = requireTargetId(targetId);
        folderService.ensureDefaultFolder(userId);
        List<Long> folderIds = nullSafeIds(
                itemMapper.selectFolderIdsByUserAndTarget(userId, type.getCode(), resolvedTargetId));
        long favoriteCount = countService.getCount(type, resolvedTargetId);
        return FavoriteStatusVO.builder()
                .favorited(!folderIds.isEmpty())
                .favoriteCount(favoriteCount)
                .folderIds(folderIds)
                .build();
    }

    private FavoriteTargetType resolveTargetType(String targetType) {
        FavoriteTargetType type = FavoriteTargetType.fromName(targetType);
        if (type == null) {
            throw new BizException(FavoriteErrorCode.TARGET_TYPE_UNSUPPORTED);
        }
        return type;
    }

    private Long requireTargetId(Long targetId) {
        if (targetId == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏目标ID不能为空");
        }
        return targetId;
    }

    private List<Long> resolveAddFolderIds(List<Long> requestFolderIds, FavoriteFolder defaultFolder) {
        if (requestFolderIds == null || requestFolderIds.isEmpty()) {
            return Collections.singletonList(defaultFolder.getId());
        }
        return normalizeFolderIds(requestFolderIds);
    }

    private List<Long> normalizeFolderIds(List<Long> folderIds) {
        TreeSet<Long> sorted = new TreeSet<>();
        for (Long folderId : folderIds) {
            if (folderId == null) {
                throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹ID不能为空");
            }
            sorted.add(folderId);
        }
        if (sorted.size() > FavoriteFolderService.MAX_FOLDER_COUNT) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹ID数量不能超过 20 个");
        }
        return new ArrayList<>(sorted);
    }

    private List<FavoriteFolder> lockAndValidateFolders(Long userId, List<Long> sortedFolderIds) {
        List<FavoriteFolder> folders = folderMapper.selectByIdsForUpdate(sortedFolderIds);
        if (folders == null || folders.size() != sortedFolderIds.size()) {
            throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
        }
        for (FavoriteFolder folder : folders) {
            if (folder == null || !userId.equals(folder.getUserId())) {
                throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
            }
        }
        return folders;
    }

    private static List<Long> nullSafeIds(List<Long> ids) {
        return ids == null ? Collections.emptyList() : ids;
    }
}
