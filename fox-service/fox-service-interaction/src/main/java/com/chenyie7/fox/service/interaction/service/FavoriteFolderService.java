package com.chenyie7.fox.service.interaction.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCode;
import com.chenyie7.fox.service.interaction.dto.FavoriteItemQuery;
import com.chenyie7.fox.service.interaction.dto.FolderCreateRequest;
import com.chenyie7.fox.service.interaction.dto.FolderSortRequest;
import com.chenyie7.fox.service.interaction.dto.FolderUpdateRequest;
import com.chenyie7.fox.service.interaction.entity.FavoriteFolder;
import com.chenyie7.fox.service.interaction.entity.FavoriteItem;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetType;
import com.chenyie7.fox.service.interaction.enums.FavoriteVisibility;
import com.chenyie7.fox.service.interaction.exception.FavoriteErrorCode;
import com.chenyie7.fox.service.interaction.mapper.FavoriteFolderMapper;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.model.IdCount;
import com.chenyie7.fox.service.interaction.vo.FavoriteFolderVO;
import com.chenyie7.fox.service.interaction.vo.FavoriteItemPageVO;
import com.chenyie7.fox.service.interaction.vo.FavoriteItemVO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 收藏夹服务：默认收藏夹初始化、收藏夹维护、排序、公开列表与内容分页。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@Service
@RequiredArgsConstructor
public class FavoriteFolderService {

    /**
     * 默认收藏夹名称
     */
    public static final String DEFAULT_FOLDER_NAME = "默认收藏夹";

    private static final int DEFAULT_FOLDER_SORT_ORDER = 0;

    private static final int EMPTY_MAX_SORT_ORDER = -1;

    /**
     * 每个用户收藏夹数量上限（含默认收藏夹）。
     */
    public static final int MAX_FOLDER_COUNT = 20;

    private static final int MAX_FOLDER_NAME_LENGTH = 30;

    private static final int MAX_DESCRIPTION_LENGTH = 200;

    private final FavoriteFolderMapper folderMapper;

    private final FavoriteItemMapper itemMapper;

    private final FavoriteCountService countService;

    private final SnowflakeId snowflakeId;

    /**
     * 确保用户存在默认收藏夹（名称“默认收藏夹”、私密、排序第一），首次访问时自动创建。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteFolder ensureDefaultFolder(Long userId) {
        FavoriteFolder existing = folderMapper.selectDefaultByUserId(userId);
        if (existing != null) {
            return existing;
        }
        folderMapper.insertDefaultFolder(snowflakeId.generate(), userId, DEFAULT_FOLDER_NAME, null,
                FavoriteVisibility.PRIVATE.getCode(), DEFAULT_FOLDER_SORT_ORDER);
        FavoriteFolder created = folderMapper.selectDefaultByUserId(userId);
        if (created == null) {
            created = folderMapper.selectDefaultByUserId(userId);
        }
        if (created == null) {
            throw new BizException(CommonErrorCode.BUSINESS_ERROR, "默认收藏夹创建失败");
        }
        return created;
    }

    /**
     * 查询当前用户的收藏夹列表，按排序值升序；带目标参数时返回 containsTarget。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<FavoriteFolderVO> listFolders(Long userId, String targetType, Long targetId) {
        if ((targetType == null) != (targetId == null)) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏目标类型和ID需同时传入");
        }
        FavoriteTargetType type = null;
        if (targetType != null) {
            type = FavoriteTargetType.fromName(targetType);
            if (type == null) {
                throw new BizException(FavoriteErrorCode.TARGET_TYPE_UNSUPPORTED);
            }
        }
        ensureDefaultFolder(userId);
        List<FavoriteFolder> folders = nullSafeFolders(folderMapper.selectByUser(userId));
        Map<Long, Long> counts = loadFolderItemCounts(folders);
        Set<Long> containedFolderIds = Collections.emptySet();
        if (type != null) {
            containedFolderIds = new HashSet<>(
                    nullSafeIds(itemMapper.selectFolderIdsByUserAndTarget(userId, type.getCode(), targetId)));
        }
        List<FavoriteFolderVO> result = new ArrayList<>(folders.size());
        for (FavoriteFolder folder : folders) {
            Boolean containsTarget = type == null ? null : containedFolderIds.contains(folder.getId());
            result.add(toFolderVO(folder, counts.getOrDefault(folder.getId(), 0L), containsTarget));
        }
        return result;
    }

    /**
     * 新建收藏夹：先锁定默认收藏夹串行化，校验数量上限与名称唯一，排在最后。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteFolderVO createFolder(Long userId, FolderCreateRequest request) {
        String name = normalizeFolderName(request == null ? null : request.getName());
        String description = normalizeDescription(request == null ? null : request.getDescription());
        FavoriteVisibility visibility = request == null || request.getVisibility() == null
                ? FavoriteVisibility.PRIVATE : request.getVisibility();
        ensureDefaultFolder(userId);
        folderMapper.selectDefaultForUpdate(userId);
        List<FavoriteFolder> folders = nullSafeFolders(folderMapper.selectByUser(userId));
        if (folders.size() >= MAX_FOLDER_COUNT) {
            throw new BizException(FavoriteErrorCode.FOLDER_LIMIT_EXCEEDED);
        }
        int maxSortOrder = EMPTY_MAX_SORT_ORDER;
        for (FavoriteFolder existing : folders) {
            if (name.equals(existing.getName())) {
                throw new BizException(FavoriteErrorCode.FOLDER_NAME_DUPLICATE);
            }
            int order = existing.getSortOrder() == null ? 0 : existing.getSortOrder();
            if (order > maxSortOrder) {
                maxSortOrder = order;
            }
        }
        FavoriteFolder folder = new FavoriteFolder();
        folder.setId(snowflakeId.generate());
        folder.setUserId(userId);
        folder.setName(name);
        folder.setDescription(description);
        folder.setVisibility(visibility.getCode());
        folder.setDefaultFlag(false);
        folder.setSortOrder(maxSortOrder + 1);
        try {
            folderMapper.insert(folder);
        } catch (DuplicateKeyException ex) {
            throw new BizException(FavoriteErrorCode.FOLDER_NAME_DUPLICATE);
        }
        return toFolderVO(folder, 0L, null);
    }

    /**
     * 修改收藏夹，只更新请求中的非空字段。
     */
    @Transactional(rollbackFor = Exception.class)
    public FavoriteFolderVO updateFolder(Long userId, FolderUpdateRequest request) {
        Long folderId = request == null ? null : request.getFolderId();
        if (folderId == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹ID不能为空");
        }
        ensureDefaultFolder(userId);
        FavoriteFolder folder = folderMapper.selectByIdForUpdate(folderId);
        if (folder == null || !userId.equals(folder.getUserId())) {
            throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
        }
        FavoriteFolder update = new FavoriteFolder();
        update.setId(folderId);
        boolean hasUpdate = false;
        if (request.getName() != null) {
            String name = normalizeFolderName(request.getName());
            if (!name.equals(folder.getName())) {
                FavoriteFolder sameName = folderMapper.selectByUserIdAndName(userId, name);
                if (sameName != null && !folderId.equals(sameName.getId())) {
                    throw new BizException(FavoriteErrorCode.FOLDER_NAME_DUPLICATE);
                }
                update.setName(name);
                folder.setName(name);
                hasUpdate = true;
            }
        }
        if (request.getDescription() != null) {
            update.setDescription(normalizeDescription(request.getDescription()));
            folder.setDescription(update.getDescription());
            hasUpdate = true;
        }
        if (request.getVisibility() != null) {
            update.setVisibility(request.getVisibility().getCode());
            folder.setVisibility(update.getVisibility());
            hasUpdate = true;
        }
        if (hasUpdate) {
            try {
                folderMapper.updateById(update);
            } catch (DuplicateKeyException ex) {
                throw new BizException(FavoriteErrorCode.FOLDER_NAME_DUPLICATE);
            }
        }
        long itemCount = itemMapper.countByFolder(folderId);
        return toFolderVO(folder, itemCount, null);
    }

    /**
     * 删除自建收藏夹：连带逻辑删除明细，不搬移内容；默认收藏夹不可删除。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFolder(Long userId, Long folderId) {
        if (folderId == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹ID不能为空");
        }
        ensureDefaultFolder(userId);
        FavoriteFolder folder = folderMapper.selectByIdForUpdate(folderId);
        if (folder == null || !userId.equals(folder.getUserId())) {
            throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
        }
        if (Boolean.TRUE.equals(folder.getDefaultFlag())) {
            throw new BizException(FavoriteErrorCode.DEFAULT_FOLDER_CANNOT_DELETE);
        }
        List<FavoriteItem> targets = nullSafeItems(itemMapper.selectDistinctTargetsByFolderId(folderId));
        itemMapper.logicalDeleteByFolderId(folderId);
        folderMapper.deleteById(folderId);
        for (FavoriteItem target : targets) {
            FavoriteTargetType type = FavoriteTargetType.fromCode(target.getTargetType());
            if (type != null && target.getTargetId() != null) {
                countService.evictAfterCommit(type, target.getTargetId());
            }
        }
    }

    /**
     * 收藏夹排序：传入的列表必须恰好是该用户的全部收藏夹，事务内统一重排。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<FavoriteFolderVO> sortFolders(Long userId, FolderSortRequest request) {
        List<Long> folderIds = request == null ? null : request.getFolderIds();
        if (folderIds == null || folderIds.isEmpty() || folderIds.size() > MAX_FOLDER_COUNT) {
            throw new BizException(FavoriteErrorCode.INVALID_FOLDER_SORT);
        }
        Set<Long> requestedIds = new HashSet<>();
        for (Long folderId : folderIds) {
            if (folderId == null || !requestedIds.add(folderId)) {
                throw new BizException(FavoriteErrorCode.INVALID_FOLDER_SORT);
            }
        }
        ensureDefaultFolder(userId);
        List<FavoriteFolder> lockedFolders = nullSafeFolders(folderMapper.selectByUserForUpdate(userId));
        if (lockedFolders.size() != folderIds.size()) {
            throw new BizException(FavoriteErrorCode.INVALID_FOLDER_SORT);
        }
        Map<Long, FavoriteFolder> folderMap = new HashMap<>();
        for (FavoriteFolder folder : lockedFolders) {
            folderMap.put(folder.getId(), folder);
        }
        if (!folderMap.keySet().equals(requestedIds)) {
            throw new BizException(FavoriteErrorCode.INVALID_FOLDER_SORT);
        }
        Map<Long, Long> counts = loadFolderItemCounts(lockedFolders);
        List<FavoriteFolderVO> result = new ArrayList<>(folderIds.size());
        for (int index = 0; index < folderIds.size(); index++) {
            Long folderId = folderIds.get(index);
            FavoriteFolder folder = folderMap.get(folderId);
            FavoriteFolder update = new FavoriteFolder();
            update.setId(folderId);
            update.setSortOrder(index);
            folderMapper.updateById(update);
            folder.setSortOrder(index);
            result.add(toFolderVO(folder, counts.getOrDefault(folderId, 0L), null));
        }
        return result;
    }

    /**
     * 查询指定用户的公开收藏夹列表（不含私密收藏夹），按排序值升序。
     */
    @Transactional(readOnly = true, rollbackFor = Exception.class)
    public List<FavoriteFolderVO> listPublicFolders(Long targetUserId) {
        List<FavoriteFolder> folders = nullSafeFolders(
                folderMapper.selectPublicByUserId(targetUserId, FavoriteVisibility.PUBLIC.getCode()));
        Map<Long, Long> counts = loadFolderItemCounts(folders);
        List<FavoriteFolderVO> result = new ArrayList<>(folders.size());
        for (FavoriteFolder folder : folders) {
            result.add(toFolderVO(folder, counts.getOrDefault(folder.getId(), 0L), null));
        }
        return result;
    }

    /**
     * 收藏夹内容分页，按收藏时间倒序；本人可看任意自己的收藏夹，他人仅可看公开收藏夹。
     */
    @Transactional(readOnly = true, rollbackFor = Exception.class)
    public FavoriteItemPageVO listFolderItems(Long currentUserId, FavoriteItemQuery query) {
        if (query == null || query.getFolderId() == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹ID不能为空");
        }
        Long folderId = query.getFolderId();
        FavoriteFolder folder = folderMapper.selectById(folderId);
        if (folder == null) {
            throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
        }
        boolean owner = Objects.equals(currentUserId, folder.getUserId());
        if (!owner && FavoriteVisibility.fromCode(folder.getVisibility()) != FavoriteVisibility.PUBLIC) {
            throw new BizException(FavoriteErrorCode.FOLDER_NOT_FOUND);
        }
        Page<FavoriteItem> pageResult = itemMapper.selectPageByFolderId(query.toPage(), folderId);
        List<FavoriteItemVO> records = new ArrayList<>();
        if (pageResult != null && pageResult.getRecords() != null) {
            for (FavoriteItem item : pageResult.getRecords()) {
                FavoriteTargetType type = FavoriteTargetType.fromCode(item.getTargetType());
                records.add(FavoriteItemVO.builder()
                        .targetType(type == null ? null : type.name())
                        .targetId(item.getTargetId())
                        .favoriteTime(item.getCreateTime())
                        .build());
            }
        }
        long total = pageResult == null ? 0L : pageResult.getTotal();
        long pageNum = pageResult == null ? query.resolvePageNum() : pageResult.getCurrent();
        long pageSize = pageResult == null ? query.resolvePageSize() : pageResult.getSize();
        long itemCount = itemMapper.countByFolder(folderId);
        return FavoriteItemPageVO.builder()
                .records(records)
                .total(total)
                .pageNum(pageNum)
                .pageSize(pageSize)
                .folderId(folderId)
                .itemCount(itemCount)
                .build();
    }

    private FavoriteFolderVO toFolderVO(FavoriteFolder folder, long itemCount, Boolean containsTarget) {
        return FavoriteFolderVO.builder()
                .folderId(folder.getId())
                .name(folder.getName())
                .description(folder.getDescription())
                .visibility(FavoriteVisibility.fromCode(folder.getVisibility()))
                .defaultFlag(Boolean.TRUE.equals(folder.getDefaultFlag()))
                .sortOrder(folder.getSortOrder() == null ? 0 : folder.getSortOrder())
                .itemCount(itemCount)
                .containsTarget(containsTarget)
                .build();
    }

    private Map<Long, Long> loadFolderItemCounts(List<FavoriteFolder> folders) {
        if (folders.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> folderIds = new ArrayList<>(folders.size());
        for (FavoriteFolder folder : folders) {
            if (folder != null && folder.getId() != null) {
                folderIds.add(folder.getId());
            }
        }
        if (folderIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<IdCount> rows = itemMapper.countByFolderIds(folderIds);
        Map<Long, Long> counts = new HashMap<>();
        if (rows != null) {
            for (IdCount row : rows) {
                if (row != null && row.getId() != null) {
                    counts.put(row.getId(), row.getCount() == null ? 0L : row.getCount());
                }
            }
        }
        return counts;
    }

    private String normalizeFolderName(String name) {
        if (name == null) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹名称不能为空");
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_FOLDER_NAME_LENGTH) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹名称长度需为 1-30 字");
        }
        return trimmed;
    }

    private String normalizeDescription(String description) {
        if (description != null && description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new BizException(CommonErrorCode.BAD_REQUEST, "收藏夹简介长度不能超过 200 字");
        }
        return description;
    }

    private static List<FavoriteFolder> nullSafeFolders(List<FavoriteFolder> folders) {
        return folders == null ? Collections.emptyList() : folders;
    }

    private static List<Long> nullSafeIds(List<Long> ids) {
        return ids == null ? Collections.emptyList() : ids;
    }

    private static List<FavoriteItem> nullSafeItems(List<FavoriteItem> items) {
        return items == null ? Collections.emptyList() : items;
    }
}
