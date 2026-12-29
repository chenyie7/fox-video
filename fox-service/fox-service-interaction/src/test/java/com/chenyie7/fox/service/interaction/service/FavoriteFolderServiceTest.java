package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.chenyie7.fox.common.exception.BizException;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

/**
 * FavoriteFolderServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class FavoriteFolderServiceTest {

    private static final Long USER_ID = 1L;

    private static final Long OTHER_USER_ID = 2L;

    private static final Long DEFAULT_ID = 10L;

    @Mock
    private FavoriteFolderMapper folderMapper;

    @Mock
    private FavoriteItemMapper itemMapper;

    @Mock
    private FavoriteCountService countService;

    @Mock
    private SnowflakeId snowflakeId;

    private FavoriteFolderService folderService;

    @BeforeEach
    void setUp() {
        folderService = new FavoriteFolderService(folderMapper, itemMapper, countService, snowflakeId);
    }

    // ---------- ensureDefaultFolder ----------

    @Test
    void shouldReturnExistingDefaultFolderWithoutInsert() {
        FavoriteFolder existing = defaultFolder();
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(existing);

        FavoriteFolder result = folderService.ensureDefaultFolder(USER_ID);

        assertSame(existing, result);
        verify(folderMapper, never()).insertDefaultFolder(any(), any(), any(), any(), any(), any());
        verifyNoInteractions(snowflakeId);
    }

    @Test
    void shouldCreateDefaultFolderWithPrivateVisibilityAtFirstOrderWhenMissing() {
        FavoriteFolder created = defaultFolder();
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(null, created);
        when(snowflakeId.generate()).thenReturn(501L);

        FavoriteFolder result = folderService.ensureDefaultFolder(USER_ID);

        assertSame(created, result);
        verify(folderMapper).insertDefaultFolder(501L, USER_ID, "默认收藏夹", null, 2, 0);
        verify(folderMapper, times(2)).selectDefaultByUserId(USER_ID);
    }

    @Test
    void shouldThrowBusinessErrorWhenDefaultFolderCreationFails() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(null);
        when(snowflakeId.generate()).thenReturn(502L);

        BizException ex = assertThrows(BizException.class, () -> folderService.ensureDefaultFolder(USER_ID));

        assertEquals("A10005", ex.getCode());
        verify(folderMapper, times(3)).selectDefaultByUserId(USER_ID);
    }

    @Test
    void shouldRetrySelectOnceWhenDefaultFolderMissingAfterInsert() {
        FavoriteFolder created = defaultFolder();
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(null, null, created);
        when(snowflakeId.generate()).thenReturn(503L);

        FavoriteFolder result = folderService.ensureDefaultFolder(USER_ID);

        assertSame(created, result);
        verify(folderMapper, times(3)).selectDefaultByUserId(USER_ID);
    }

    // ---------- listFolders ----------

    @Test
    void shouldListFoldersWithCountsAndContainsTargetWhenTargetProvided() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        FavoriteFolder publicFolder = folder(10L, USER_ID, "默认收藏夹", 1, true, 0);
        FavoriteFolder privateFolder = folder(20L, USER_ID, "私密", 2, false, 1);
        when(folderMapper.selectByUser(USER_ID)).thenReturn(Arrays.asList(publicFolder, privateFolder));
        when(itemMapper.countByFolderIds(Arrays.asList(10L, 20L)))
                .thenReturn(Arrays.asList(idCount(10L, 2L), idCount(20L, 5L)));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, 100L))
                .thenReturn(Collections.singletonList(10L));

        List<FavoriteFolderVO> result = folderService.listFolders(USER_ID, "VIDEO", 100L);

        assertEquals(2, result.size());
        FavoriteFolderVO first = result.get(0);
        assertEquals(10L, first.getFolderId());
        assertEquals("默认收藏夹", first.getName());
        assertEquals(FavoriteVisibility.PUBLIC, first.getVisibility());
        assertTrue(first.getDefaultFlag());
        assertEquals(0, first.getSortOrder());
        assertEquals(2L, first.getItemCount());
        assertTrue(first.getContainsTarget());
        FavoriteFolderVO second = result.get(1);
        assertEquals(20L, second.getFolderId());
        assertEquals(FavoriteVisibility.PRIVATE, second.getVisibility());
        assertFalse(second.getDefaultFlag());
        assertEquals(1, second.getSortOrder());
        assertEquals(5L, second.getItemCount());
        assertFalse(second.getContainsTarget());
    }

    @Test
    void shouldListFoldersWithoutContainsTargetWhenNoTarget() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(folder(10L, USER_ID, "默认收藏夹", 2, true, 0)));

        List<FavoriteFolderVO> result = folderService.listFolders(USER_ID, null, null);

        assertEquals(1, result.size());
        assertNull(result.get(0).getContainsTarget());
        assertEquals(0L, result.get(0).getItemCount());
        verify(itemMapper, never()).selectFolderIdsByUserAndTarget(any(), any(), any());
    }

    @Test
    void shouldReturnEmptyFolderListWhenNoFoldersExist() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID)).thenReturn(null);

        List<FavoriteFolderVO> result = folderService.listFolders(USER_ID, null, null);

        assertTrue(result.isEmpty());
        verify(itemMapper, never()).countByFolderIds(any());
    }

    @Test
    void shouldHandleNullCountRowFieldsInListFolders() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(folder(10L, USER_ID, "默认收藏夹", 2, true, 0)));
        when(itemMapper.countByFolderIds(Collections.singletonList(10L)))
                .thenReturn(Arrays.asList(null, idCount(null, 3L), idCount(10L, null)));

        List<FavoriteFolderVO> result = folderService.listFolders(USER_ID, null, null);

        assertEquals(0L, result.get(0).getItemCount());
    }

    @Test
    void shouldRejectUnsupportedTargetTypeInListFolders() {
        BizException ex = assertThrows(BizException.class,
                () -> folderService.listFolders(USER_ID, "AUDIO", 100L));

        assertEquals(FavoriteErrorCode.TARGET_TYPE_UNSUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldRejectPartialTargetParamsInListFolders() {
        BizException missingId = assertThrows(BizException.class,
                () -> folderService.listFolders(USER_ID, "VIDEO", null));
        BizException missingType = assertThrows(BizException.class,
                () -> folderService.listFolders(USER_ID, null, 100L));

        assertEquals("A10000", missingId.getCode());
        assertEquals("A10000", missingType.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    // ---------- createFolder ----------

    @Test
    void shouldCreateFolderWithTrimmedNameAndDefaultPrivateVisibilityAtEnd() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(folder(10L, USER_ID, "默认收藏夹", 2, true, 0)));
        when(snowflakeId.generate()).thenReturn(50L);
        FolderCreateRequest request = createRequest("  新收藏夹  ", "简介", null);

        FavoriteFolderVO result = folderService.createFolder(USER_ID, request);

        assertEquals(50L, result.getFolderId());
        assertEquals("新收藏夹", result.getName());
        assertEquals("简介", result.getDescription());
        assertEquals(FavoriteVisibility.PRIVATE, result.getVisibility());
        assertFalse(result.getDefaultFlag());
        assertEquals(1, result.getSortOrder());
        assertEquals(0L, result.getItemCount());
        assertNull(result.getContainsTarget());
        ArgumentCaptor<FavoriteFolder> captor = ArgumentCaptor.forClass(FavoriteFolder.class);
        verify(folderMapper).insert(captor.capture());
        FavoriteFolder inserted = captor.getValue();
        assertEquals(50L, inserted.getId());
        assertEquals(USER_ID, inserted.getUserId());
        assertEquals("新收藏夹", inserted.getName());
        assertEquals("简介", inserted.getDescription());
        assertEquals(2, inserted.getVisibility());
        assertFalse(inserted.getDefaultFlag());
        assertEquals(1, inserted.getSortOrder());
        verify(folderMapper).selectDefaultForUpdate(USER_ID);
    }

    @Test
    void shouldCreatePublicFolderWithProvidedVisibilityAndSortAfterMaxOrder() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID)).thenReturn(Arrays.asList(
                folder(10L, USER_ID, "默认收藏夹", 2, true, 0),
                folder(11L, USER_ID, "已有", 2, false, 5)));
        when(snowflakeId.generate()).thenReturn(51L);
        FolderCreateRequest request = createRequest("公开夹", "简介", FavoriteVisibility.PUBLIC);

        FavoriteFolderVO result = folderService.createFolder(USER_ID, request);

        assertEquals(FavoriteVisibility.PUBLIC, result.getVisibility());
        assertEquals(6, result.getSortOrder());
        assertEquals(51L, result.getFolderId());
    }

    @Test
    void shouldCreateFolderWithSortOrderOneWhenExistingSortOrderNull() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(folder(10L, USER_ID, "默认收藏夹", 2, true, null)));
        when(snowflakeId.generate()).thenReturn(52L);

        FavoriteFolderVO result = folderService.createFolder(USER_ID, createRequest("新夹", null, null));

        assertEquals(1, result.getSortOrder());
    }

    @Test
    void shouldRejectCreateWhenFolderLimitReached() {
        List<FavoriteFolder> folders = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            folders.add(folder(100L + i, USER_ID, "夹" + i, 2, i == 0, i));
        }
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID)).thenReturn(folders);

        BizException ex = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest("第21个", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_LIMIT_EXCEEDED.getCode(), ex.getCode());
        verify(folderMapper, never()).insert(any(FavoriteFolder.class));
    }

    @Test
    void shouldRejectCreateWhenNameDuplicate() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(folder(10L, USER_ID, "重复名", 2, true, 0)));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest(" 重复名 ", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NAME_DUPLICATE.getCode(), ex.getCode());
        verify(folderMapper, never()).insert(any(FavoriteFolder.class));
    }

    @Test
    void shouldMapInsertDuplicateKeyToFolderNameDuplicate() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(defaultFolder()));
        when(snowflakeId.generate()).thenReturn(53L);
        when(folderMapper.insert(any(FavoriteFolder.class))).thenThrow(new DuplicateKeyException("dup"));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest("新夹", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NAME_DUPLICATE.getCode(), ex.getCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "1234567890123456789012345678901"})
    void shouldRejectCreateWhenNameInvalid(String name) {
        BizException ex = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest(name, null, null)));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, snowflakeId);
    }

    @Test
    void shouldRejectCreateWhenNameOrRequestNull() {
        BizException nullName = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest(null, null, null)));
        BizException nullRequest = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, null));

        assertEquals("A10000", nullName.getCode());
        assertEquals("A10000", nullRequest.getCode());
        verifyNoInteractions(folderMapper);
    }

    @Test
    void shouldRejectCreateWhenDescriptionTooLong() {
        String description = "a".repeat(201);

        BizException ex = assertThrows(BizException.class,
                () -> folderService.createFolder(USER_ID, createRequest("新夹", description, null)));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper);
    }

    @Test
    void shouldAcceptMaxLengthNameAndDescription() {
        String name = "a".repeat(30);
        String description = "b".repeat(200);
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectDefaultForUpdate(USER_ID)).thenReturn(defaultFolder());
        when(folderMapper.selectByUser(USER_ID))
                .thenReturn(Collections.singletonList(defaultFolder()));
        when(snowflakeId.generate()).thenReturn(54L);

        FavoriteFolderVO result = folderService.createFolder(USER_ID,
                createRequest(name, description, null));

        assertEquals(name, result.getName());
        assertEquals(description, result.getDescription());
    }

    // ---------- updateFolder ----------

    @Test
    void shouldUpdateAllProvidedFieldsAndReturnFreshInfo() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        existing.setDescription("旧简介");
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(folderMapper.selectByUserIdAndName(USER_ID, "新名")).thenReturn(null);
        when(itemMapper.countByFolder(20L)).thenReturn(7L);
        FolderUpdateRequest request = updateRequest(20L, " 新名 ", "新简介", FavoriteVisibility.PUBLIC);

        FavoriteFolderVO result = folderService.updateFolder(USER_ID, request);

        assertEquals(20L, result.getFolderId());
        assertEquals("新名", result.getName());
        assertEquals("新简介", result.getDescription());
        assertEquals(FavoriteVisibility.PUBLIC, result.getVisibility());
        assertEquals(7L, result.getItemCount());
        ArgumentCaptor<FavoriteFolder> captor = ArgumentCaptor.forClass(FavoriteFolder.class);
        verify(folderMapper).updateById(captor.capture());
        assertEquals(20L, captor.getValue().getId());
        assertEquals("新名", captor.getValue().getName());
        assertEquals("新简介", captor.getValue().getDescription());
        assertEquals(1, captor.getValue().getVisibility());
    }

    @Test
    void shouldUpdateOnlyDescriptionAndVisibilityWhenNameNull() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(itemMapper.countByFolder(20L)).thenReturn(0L);

        FolderUpdateRequest request = updateRequest(20L, null, "新简介", FavoriteVisibility.PUBLIC);
        folderService.updateFolder(USER_ID, request);

        ArgumentCaptor<FavoriteFolder> captor = ArgumentCaptor.forClass(FavoriteFolder.class);
        verify(folderMapper).updateById(captor.capture());
        assertNull(captor.getValue().getName());
        assertEquals("新简介", captor.getValue().getDescription());
        assertEquals(1, captor.getValue().getVisibility());
    }

    @Test
    void shouldReturnExistingFolderWithoutUpdateWhenNoFieldsProvided() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(itemMapper.countByFolder(20L)).thenReturn(4L);

        FavoriteFolderVO result = folderService.updateFolder(USER_ID, updateRequest(20L, null, null, null));

        assertEquals("旧名", result.getName());
        assertEquals(4L, result.getItemCount());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
        verify(folderMapper, never()).selectByUserIdAndName(any(), any());
    }

    @Test
    void shouldSkipDuplicateCheckAndUpdateWhenNameUnchanged() {
        FavoriteFolder existing = folder(20L, USER_ID, "同名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(itemMapper.countByFolder(20L)).thenReturn(0L);

        folderService.updateFolder(USER_ID, updateRequest(20L, " 同名 ", null, null));

        verify(folderMapper, never()).selectByUserIdAndName(any(), any());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
    }

    @Test
    void shouldAllowUpdateWhenSameNameBelongsToSelf() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(folderMapper.selectByUserIdAndName(USER_ID, "新名")).thenReturn(existing);
        when(itemMapper.countByFolder(20L)).thenReturn(0L);

        FavoriteFolderVO result = folderService.updateFolder(USER_ID,
                updateRequest(20L, "新名", null, null));

        assertEquals("新名", result.getName());
        verify(folderMapper).updateById(any(FavoriteFolder.class));
    }

    @Test
    void shouldRejectUpdateWhenFolderNotFoundOrOwnedByOtherUser() {
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(null);
        when(folderMapper.selectByIdForUpdate(21L)).thenReturn(folder(21L, OTHER_USER_ID, "他人", 2, false, 0));

        BizException notFound = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(20L, "新名", null, null)));
        BizException other = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(21L, "新名", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), notFound.getCode());
        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), other.getCode());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
    }

    @Test
    void shouldRejectUpdateWhenNameDuplicateForAnotherFolder() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(folderMapper.selectByUserIdAndName(USER_ID, "重复")).thenReturn(folder(99L, USER_ID, "重复", 2, false, 1));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(20L, "重复", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NAME_DUPLICATE.getCode(), ex.getCode());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
    }

    @Test
    void shouldMapUpdateDuplicateKeyToFolderNameDuplicate() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);
        when(folderMapper.selectByUserIdAndName(USER_ID, "新名")).thenReturn(null);
        when(folderMapper.updateById(any(FavoriteFolder.class))).thenThrow(new DuplicateKeyException("dup"));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(20L, "新名", null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NAME_DUPLICATE.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectUpdateWhenFolderIdNull() {
        BizException ex = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(null, "新名", null, null)));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldRejectUpdateWhenNameBlankOrDescriptionTooLong() {
        FavoriteFolder existing = folder(20L, USER_ID, "旧名", 2, false, 3);
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(existing);

        BizException blankName = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID, updateRequest(20L, "  ", null, null)));
        BizException longDesc = assertThrows(BizException.class,
                () -> folderService.updateFolder(USER_ID,
                        updateRequest(20L, null, "a".repeat(201), null)));

        assertEquals("A10000", blankName.getCode());
        assertEquals("A10000", longDesc.getCode());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
    }

    // ---------- deleteFolder ----------

    @Test
    void shouldDeleteFolderItemsAndEvictAffectedTargetCaches() {
        stubExistingDefault();
        FavoriteFolder custom = folder(20L, USER_ID, "自建", 2, false, 1);
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(custom);
        FavoriteItem target100 = item(100L, 20L, USER_ID, 1, 1000L, null);
        FavoriteItem target200 = item(101L, 20L, USER_ID, 1, 2000L, null);
        when(itemMapper.selectDistinctTargetsByFolderId(20L)).thenReturn(Arrays.asList(target100, target200));

        folderService.deleteFolder(USER_ID, 20L);

        verify(itemMapper).logicalDeleteByFolderId(20L);
        verify(folderMapper).deleteById(20L);
        verify(countService).evictAfterCommit(FavoriteTargetType.VIDEO, 1000L);
        verify(countService).evictAfterCommit(FavoriteTargetType.VIDEO, 2000L);
    }

    @Test
    void shouldRejectDeleteDefaultFolder() {
        stubExistingDefault();
        FavoriteFolder defaultFolder = defaultFolder();
        when(folderMapper.selectByIdForUpdate(DEFAULT_ID)).thenReturn(defaultFolder);

        BizException ex = assertThrows(BizException.class,
                () -> folderService.deleteFolder(USER_ID, DEFAULT_ID));

        assertEquals(FavoriteErrorCode.DEFAULT_FOLDER_CANNOT_DELETE.getCode(), ex.getCode());
        verify(itemMapper, never()).logicalDeleteByFolderId(any());
        verify(folderMapper, never()).deleteById(any());
    }

    @Test
    void shouldRejectDeleteWhenFolderNotFoundOrOwnedByOtherUser() {
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(null);
        when(folderMapper.selectByIdForUpdate(21L)).thenReturn(folder(21L, OTHER_USER_ID, "他人", 2, false, 0));

        BizException notFound = assertThrows(BizException.class,
                () -> folderService.deleteFolder(USER_ID, 20L));
        BizException other = assertThrows(BizException.class,
                () -> folderService.deleteFolder(USER_ID, 21L));

        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), notFound.getCode());
        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), other.getCode());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldRejectDeleteWhenFolderIdNull() {
        BizException ex = assertThrows(BizException.class, () -> folderService.deleteFolder(USER_ID, null));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldSkipUnknownTargetTypeAndNullTargetsWhenEvictingOnDelete() {
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(folder(20L, USER_ID, "自建", 2, false, 1));
        FavoriteItem unknownType = item(100L, 20L, USER_ID, 99, 1000L, null);
        FavoriteItem nullTargetId = item(101L, 20L, USER_ID, 1, null, null);
        when(itemMapper.selectDistinctTargetsByFolderId(20L))
                .thenReturn(Arrays.asList(unknownType, nullTargetId));

        folderService.deleteFolder(USER_ID, 20L);

        verifyNoInteractions(countService);
        verify(folderMapper).deleteById(20L);
    }

    @Test
    void shouldDeleteFolderWithoutEvictWhenNoTargets() {
        stubExistingDefault();
        when(folderMapper.selectByIdForUpdate(20L)).thenReturn(folder(20L, USER_ID, "自建", 2, false, 1));
        when(itemMapper.selectDistinctTargetsByFolderId(20L)).thenReturn(null);

        folderService.deleteFolder(USER_ID, 20L);

        verify(itemMapper).logicalDeleteByFolderId(20L);
        verify(folderMapper).deleteById(20L);
        verifyNoInteractions(countService);
    }

    // ---------- sortFolders ----------

    @Test
    void shouldReorderAllFoldersAndReturnInRequestedOrder() {
        stubExistingDefault();
        FavoriteFolder f10 = folder(10L, USER_ID, "默认收藏夹", 2, true, 0);
        FavoriteFolder f20 = folder(20L, USER_ID, "夹二", 2, false, 1);
        FavoriteFolder f30 = folder(30L, USER_ID, "夹三", 2, false, 2);
        when(folderMapper.selectByUserForUpdate(USER_ID)).thenReturn(Arrays.asList(f10, f20, f30));
        when(itemMapper.countByFolderIds(Arrays.asList(10L, 20L, 30L)))
                .thenReturn(Collections.singletonList(idCount(20L, 4L)));
        FolderSortRequest request = sortRequest(Arrays.asList(30L, 10L, 20L));

        List<FavoriteFolderVO> result = folderService.sortFolders(USER_ID, request);

        assertEquals(Arrays.asList(30L, 10L, 20L),
                Arrays.asList(result.get(0).getFolderId(), result.get(1).getFolderId(), result.get(2).getFolderId()));
        assertEquals(0, result.get(0).getSortOrder());
        assertEquals(1, result.get(1).getSortOrder());
        assertEquals(2, result.get(2).getSortOrder());
        assertEquals(0L, result.get(0).getItemCount());
        assertEquals(4L, result.get(2).getItemCount());
        ArgumentCaptor<FavoriteFolder> captor = ArgumentCaptor.forClass(FavoriteFolder.class);
        verify(folderMapper, times(3)).updateById(captor.capture());
        List<FavoriteFolder> updates = captor.getAllValues();
        assertEquals(30L, updates.get(0).getId());
        assertEquals(0, updates.get(0).getSortOrder());
        assertEquals(10L, updates.get(1).getId());
        assertEquals(1, updates.get(1).getSortOrder());
        assertEquals(20L, updates.get(2).getId());
        assertEquals(2, updates.get(2).getSortOrder());
        verify(folderMapper).selectByUserForUpdate(USER_ID);
    }

    @Test
    void shouldRejectSortWhenListSizeExceedsFolderLimit() {
        List<Long> ids = new ArrayList<>();
        for (long id = 1; id <= FavoriteFolderService.MAX_FOLDER_COUNT + 1; id++) {
            ids.add(id);
        }

        BizException ex = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(ids)));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper, countService);
    }

    @Test
    void shouldRejectSortWhenListNullOrEmpty() {
        BizException nullRequest = assertThrows(BizException.class, () -> folderService.sortFolders(USER_ID, null));
        BizException empty = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Collections.emptyList())));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), nullRequest.getCode());
        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), empty.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldRejectSortWhenListHasNullOrDuplicateIds() {
        BizException duplicate = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Arrays.asList(10L, 10L))));
        BizException nullId = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Arrays.asList(10L, null))));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), duplicate.getCode());
        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), nullId.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldRejectSortWhenSizeMismatch() {
        stubExistingDefault();
        when(folderMapper.selectByUserForUpdate(USER_ID))
                .thenReturn(Arrays.asList(folder(10L, USER_ID, "默认", 2, true, 0),
                        folder(20L, USER_ID, "夹二", 2, false, 1)));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Collections.singletonList(10L))));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), ex.getCode());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
        verifyNoInteractions(itemMapper);
    }

    @Test
    void shouldRejectSortWhenIdsSetMismatch() {
        stubExistingDefault();
        when(folderMapper.selectByUserForUpdate(USER_ID))
                .thenReturn(Arrays.asList(folder(10L, USER_ID, "默认", 2, true, 0),
                        folder(20L, USER_ID, "夹二", 2, false, 1)));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Arrays.asList(10L, 99L))));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), ex.getCode());
        verify(folderMapper, never()).updateById(any(FavoriteFolder.class));
        verifyNoInteractions(itemMapper);
    }

    @Test
    void shouldRejectSortWhenLockedFoldersNull() {
        stubExistingDefault();
        when(folderMapper.selectByUserForUpdate(USER_ID)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> folderService.sortFolders(USER_ID, sortRequest(Collections.singletonList(10L))));

        assertEquals(FavoriteErrorCode.INVALID_FOLDER_SORT.getCode(), ex.getCode());
    }

    // ---------- listPublicFolders ----------

    @Test
    void shouldListPublicFoldersWithCountsWithoutEnsuringDefault() {
        FavoriteFolder publicFolder = folder(30L, OTHER_USER_ID, "公开夹", 1, false, 0);
        when(folderMapper.selectPublicByUserId(OTHER_USER_ID, FavoriteVisibility.PUBLIC.getCode()))
                .thenReturn(Collections.singletonList(publicFolder));
        when(itemMapper.countByFolderIds(Collections.singletonList(30L)))
                .thenReturn(Collections.singletonList(idCount(30L, 6L)));

        List<FavoriteFolderVO> result = folderService.listPublicFolders(OTHER_USER_ID);

        assertEquals(1, result.size());
        assertEquals(30L, result.get(0).getFolderId());
        assertEquals(FavoriteVisibility.PUBLIC, result.get(0).getVisibility());
        assertEquals(6L, result.get(0).getItemCount());
        assertNull(result.get(0).getContainsTarget());
        verify(folderMapper, never()).selectDefaultByUserId(any());
    }

    @Test
    void shouldListPublicFoldersReturnEmptyWhenMapperReturnsNull() {
        when(folderMapper.selectPublicByUserId(OTHER_USER_ID, FavoriteVisibility.PUBLIC.getCode())).thenReturn(null);

        List<FavoriteFolderVO> result = folderService.listPublicFolders(OTHER_USER_ID);

        assertTrue(result.isEmpty());
        verify(folderMapper, never()).selectDefaultByUserId(any());
        verifyNoInteractions(itemMapper);
    }

    // ---------- listFolderItems ----------

    @Test
    void shouldReturnPageForOwnerPrivateFolder() {
        FavoriteFolder folder = folder(20L, USER_ID, "私密", 2, false, 1);
        when(folderMapper.selectById(20L)).thenReturn(folder);
        LocalDateTime favoriteTime = LocalDateTime.of(2026, 12, 27, 10, 0, 0);
        FavoriteItem item = item(100L, 20L, USER_ID, 1, 1000L, favoriteTime);
        Page<FavoriteItem> page = new Page<>(1, 20);
        page.setRecords(Collections.singletonList(item));
        page.setTotal(1L);
        when(itemMapper.selectPageByFolderId(any(Page.class), eq(20L))).thenReturn(page);
        when(itemMapper.countByFolder(20L)).thenReturn(1L);
        FavoriteItemQuery query = itemQuery(20L, null, null);

        FavoriteItemPageVO result = folderService.listFolderItems(USER_ID, query);

        assertEquals(20L, result.getFolderId());
        assertEquals(1L, result.getTotal());
        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertEquals(1L, result.getItemCount());
        assertEquals(1, result.getRecords().size());
        assertEquals("VIDEO", result.getRecords().get(0).getTargetType());
        assertEquals(1000L, result.getRecords().get(0).getTargetId());
        assertEquals(favoriteTime, result.getRecords().get(0).getFavoriteTime());
        ArgumentCaptor<Page> pageCaptor = ArgumentCaptor.forClass(Page.class);
        verify(itemMapper).selectPageByFolderId(pageCaptor.capture(), eq(20L));
        assertEquals(1L, pageCaptor.getValue().getCurrent());
        assertEquals(20L, pageCaptor.getValue().getSize());
    }

    @Test
    void shouldAllowOtherUserViewPublicFolder() {
        when(folderMapper.selectById(30L)).thenReturn(folder(30L, OTHER_USER_ID, "公开", 1, false, 0));
        Page<FavoriteItem> page = new Page<>(2, 10);
        page.setRecords(Collections.emptyList());
        page.setTotal(15L);
        when(itemMapper.selectPageByFolderId(any(Page.class), eq(30L))).thenReturn(page);
        when(itemMapper.countByFolder(30L)).thenReturn(15L);

        FavoriteItemPageVO result = folderService.listFolderItems(USER_ID, itemQuery(30L, 2, 10));

        assertEquals(15L, result.getTotal());
        assertEquals(2L, result.getPageNum());
        assertEquals(10L, result.getPageSize());
        assertTrue(result.getRecords().isEmpty());
        verify(folderMapper, never()).selectDefaultByUserId(any());
    }

    @Test
    void shouldRejectOtherUserPrivateFolder() {
        when(folderMapper.selectById(20L)).thenReturn(folder(20L, OTHER_USER_ID, "私密", 2, false, 0));

        BizException ex = assertThrows(BizException.class,
                () -> folderService.listFolderItems(USER_ID, itemQuery(20L, null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), ex.getCode());
        verify(itemMapper, never()).selectPageByFolderId(any(), any());
    }

    @Test
    void shouldRejectFolderItemsWhenFolderNotFound() {
        when(folderMapper.selectById(20L)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> folderService.listFolderItems(USER_ID, itemQuery(20L, null, null)));

        assertEquals(FavoriteErrorCode.FOLDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectFolderItemsWhenFolderIdOrQueryNull() {
        BizException nullQuery = assertThrows(BizException.class,
                () -> folderService.listFolderItems(USER_ID, null));
        BizException nullFolderId = assertThrows(BizException.class,
                () -> folderService.listFolderItems(USER_ID, itemQuery(null, null, null)));

        assertEquals("A10000", nullQuery.getCode());
        assertEquals("A10000", nullFolderId.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    @Test
    void shouldReturnEmptyPageWithQueryDefaultsWhenMapperReturnsNullPage() {
        when(folderMapper.selectById(20L)).thenReturn(folder(20L, USER_ID, "我的", 2, false, 0));
        when(itemMapper.selectPageByFolderId(any(Page.class), eq(20L))).thenReturn(null);
        when(itemMapper.countByFolder(20L)).thenReturn(0L);

        FavoriteItemPageVO result = folderService.listFolderItems(USER_ID, itemQuery(20L, null, null));

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        assertEquals(1L, result.getPageNum());
        assertEquals(20L, result.getPageSize());
        assertEquals(0L, result.getItemCount());
    }

    @Test
    void shouldHandleNullRecordsAndUnknownTargetTypeInPage() {
        when(folderMapper.selectById(20L)).thenReturn(folder(20L, USER_ID, "我的", 2, false, 0));
        @SuppressWarnings("unchecked")
        Page<FavoriteItem> page = mock(Page.class);
        when(page.getRecords()).thenReturn(null);
        when(page.getTotal()).thenReturn(0L);
        when(page.getCurrent()).thenReturn(1L);
        when(page.getSize()).thenReturn(20L);
        when(itemMapper.selectPageByFolderId(any(Page.class), eq(20L))).thenReturn(page);
        when(itemMapper.countByFolder(20L)).thenReturn(0L);

        FavoriteItemPageVO result = folderService.listFolderItems(USER_ID, itemQuery(20L, 1, 20));

        assertTrue(result.getRecords().isEmpty());
    }

    @Test
    void shouldMapUnknownTargetTypeCodeToNullNameInRecords() {
        when(folderMapper.selectById(20L)).thenReturn(folder(20L, USER_ID, "我的", 2, false, 0));
        Page<FavoriteItem> page = new Page<>(1, 20);
        page.setRecords(Collections.singletonList(item(100L, 20L, USER_ID, 99, 1000L, null)));
        when(itemMapper.selectPageByFolderId(any(Page.class), eq(20L))).thenReturn(page);
        when(itemMapper.countByFolder(20L)).thenReturn(1L);

        FavoriteItemPageVO result = folderService.listFolderItems(USER_ID, itemQuery(20L, 1, 20));

        assertNull(result.getRecords().get(0).getTargetType());
    }

    private void stubExistingDefault() {
        when(folderMapper.selectDefaultByUserId(USER_ID)).thenReturn(defaultFolder());
    }

    private static FavoriteFolder defaultFolder() {
        return folder(DEFAULT_ID, USER_ID, "默认收藏夹", 2, true, 0);
    }

    private static FavoriteFolder folder(Long id, Long userId, String name, Integer visibility,
                                         Boolean isDefault, Integer sortOrder) {
        FavoriteFolder folder = new FavoriteFolder();
        folder.setId(id);
        folder.setUserId(userId);
        folder.setName(name);
        folder.setVisibility(visibility);
        folder.setDefaultFlag(isDefault);
        folder.setSortOrder(sortOrder);
        return folder;
    }

    private static FavoriteItem item(Long id, Long folderId, Long userId, Integer targetType,
                                     Long targetId, LocalDateTime createTime) {
        FavoriteItem item = new FavoriteItem();
        item.setId(id);
        item.setFolderId(folderId);
        item.setUserId(userId);
        item.setTargetType(targetType);
        item.setTargetId(targetId);
        item.setCreateTime(createTime);
        return item;
    }

    private static IdCount idCount(Long id, Long count) {
        IdCount row = new IdCount();
        row.setId(id);
        row.setCount(count);
        return row;
    }

    private static FolderCreateRequest createRequest(String name, String description,
                                                     FavoriteVisibility visibility) {
        FolderCreateRequest request = new FolderCreateRequest();
        request.setName(name);
        request.setDescription(description);
        request.setVisibility(visibility);
        return request;
    }

    private static FolderUpdateRequest updateRequest(Long folderId, String name, String description,
                                                     FavoriteVisibility visibility) {
        FolderUpdateRequest request = new FolderUpdateRequest();
        request.setFolderId(folderId);
        request.setName(name);
        request.setDescription(description);
        request.setVisibility(visibility);
        return request;
    }

    private static FolderSortRequest sortRequest(List<Long> folderIds) {
        FolderSortRequest request = new FolderSortRequest();
        request.setFolderIds(folderIds);
        return request;
    }

    private static FavoriteItemQuery itemQuery(Long folderId, Integer pageNum, Integer pageSize) {
        FavoriteItemQuery query = new FavoriteItemQuery();
        query.setFolderId(folderId);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return query;
    }
}
