package com.chenyie7.fox.service.interaction.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.interaction.dto.FavoriteAddRequest;
import com.chenyie7.fox.service.interaction.dto.FavoriteRemoveRequest;
import com.chenyie7.fox.service.interaction.entity.FavoriteFolder;
import com.chenyie7.fox.service.interaction.enums.FavoriteTargetTypeEnum;
import com.chenyie7.fox.service.interaction.exception.FavoriteErrorCodeEnum;
import com.chenyie7.fox.service.interaction.mapper.FavoriteFolderMapper;
import com.chenyie7.fox.service.interaction.mapper.FavoriteItemMapper;
import com.chenyie7.fox.service.interaction.vo.FavoriteStatusVO;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * FavoriteServiceTest。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    private static final Long USER_ID = 1L;

    private static final Long TARGET_ID = 100L;

    private static final Long DEFAULT_FOLDER_ID = 10L;

    @Mock
    private FavoriteFolderMapper folderMapper;

    @Mock
    private FavoriteItemMapper itemMapper;

    @Mock
    private FavoriteFolderService folderService;

    @Mock
    private FavoriteCountService countService;

    @Mock
    private FavoriteTargetValidatorRegistry validatorRegistry;

    @Mock
    private SnowflakeId snowflakeId;

    private FavoriteService favoriteService;

    @BeforeEach
    void setUp() {
        favoriteService = new FavoriteService(folderMapper, itemMapper, folderService, countService,
                validatorRegistry, snowflakeId);
    }

    // ---------- add ----------

    @Test
    void shouldAddToDefaultFolderWhenFolderIdsMissing() {
        FavoriteFolder defaultFolder = folder(DEFAULT_FOLDER_ID, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(defaultFolder);
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.emptyList(), Collections.singletonList(DEFAULT_FOLDER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(DEFAULT_FOLDER_ID)))
                .thenReturn(Collections.singletonList(defaultFolder));
        when(itemMapper.countByFolder(DEFAULT_FOLDER_ID)).thenReturn(0L);
        when(snowflakeId.generate()).thenReturn(777L);
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(3L);

        FavoriteStatusVO result = favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, null));

        assertTrue(result.isFavorited());
        assertEquals(3L, result.getFavoriteCount());
        assertEquals(Collections.singletonList(DEFAULT_FOLDER_ID), result.getFolderIds());
        verify(itemMapper).insertIgnore(777L, DEFAULT_FOLDER_ID, USER_ID, 1, TARGET_ID);
        verify(countService).evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldAddToEmptyFolderListAsDefaultFolder() {
        FavoriteFolder defaultFolder = folder(DEFAULT_FOLDER_ID, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(defaultFolder);
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.emptyList(), Collections.singletonList(DEFAULT_FOLDER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(DEFAULT_FOLDER_ID)))
                .thenReturn(Collections.singletonList(defaultFolder));
        when(itemMapper.countByFolder(DEFAULT_FOLDER_ID)).thenReturn(0L);
        when(snowflakeId.generate()).thenReturn(778L);
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(1L);

        FavoriteStatusVO result = favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, Collections.emptyList()));

        assertTrue(result.isFavorited());
        verify(itemMapper).insertIgnore(778L, DEFAULT_FOLDER_ID, USER_ID, 1, TARGET_ID);
    }

    @Test
    void shouldAddToMultipleFoldersSortedAndDeduplicated() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        FavoriteFolder folder30 = folder(30L, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Arrays.asList(20L, 30L)))
                .thenReturn(Arrays.asList(folder20, folder30));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.emptyList(), Arrays.asList(20L, 30L));
        when(itemMapper.countByFolder(anyLong())).thenReturn(0L);
        when(snowflakeId.generate()).thenReturn(801L, 802L);
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(2L);

        FavoriteStatusVO result = favoriteService.addFavorite(USER_ID,
                addRequest(TARGET_ID, Arrays.asList(30L, 20L, 30L)));

        assertEquals(Arrays.asList(20L, 30L), result.getFolderIds());
        assertEquals(2L, result.getFavoriteCount());
        verify(folderMapper).selectByIdsForUpdate(Arrays.asList(20L, 30L));
        verify(itemMapper).insertIgnore(801L, 20L, USER_ID, 1, TARGET_ID);
        verify(itemMapper).insertIgnore(802L, 30L, USER_ID, 1, TARGET_ID);
    }

    @Test
    void shouldBeIdempotentAndSkipInsertWhenTargetAlreadyInFolder() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L)))
                .thenReturn(Collections.singletonList(folder20));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.singletonList(20L), Collections.singletonList(20L));
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(5L);

        FavoriteStatusVO result = favoriteService.addFavorite(USER_ID,
                addRequest(TARGET_ID, Collections.singletonList(20L)));

        assertTrue(result.isFavorited());
        assertEquals(5L, result.getFavoriteCount());
        verify(itemMapper, never()).countByFolder(20L);
        verify(itemMapper, never()).insertIgnore(any(), any(), any(), any(), any());
        verifyNoInteractions(snowflakeId);
        verify(countService).evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldRejectWhenFolderItemLimitReached() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L)))
                .thenReturn(Collections.singletonList(folder20));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID)).thenReturn(Collections.emptyList());
        when(itemMapper.countByFolder(20L)).thenReturn(1000L);

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, Collections.singletonList(20L))));

        assertEquals(FavoriteErrorCodeEnum.FOLDER_ITEM_LIMIT_EXCEEDED.getCode(), ex.getCode());
        verify(itemMapper, never()).insertIgnore(any(), any(), any(), any(), any());
        verifyNoInteractions(countService);
    }

    @Test
    void shouldAllowAddWhenFolderHasNineHundredNinetyNineItems() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L)))
                .thenReturn(Collections.singletonList(folder20));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.emptyList(), Collections.singletonList(20L));
        when(itemMapper.countByFolder(20L)).thenReturn(999L);
        when(snowflakeId.generate()).thenReturn(900L);
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(1L);

        FavoriteStatusVO result = favoriteService.addFavorite(USER_ID,
                addRequest(TARGET_ID, Collections.singletonList(20L)));

        assertTrue(result.isFavorited());
        verify(itemMapper).insertIgnore(900L, 20L, USER_ID, 1, TARGET_ID);
    }

    @Test
    void shouldRejectAddWhenTargetValidatorRejectsTarget() {
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(false);

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, null)));

        assertEquals(FavoriteErrorCodeEnum.TARGET_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(folderService, folderMapper, itemMapper, countService, snowflakeId);
    }

    @Test
    void shouldRejectAddWhenTargetTypeNull() {
        FavoriteAddRequest request = addRequest(TARGET_ID, null);
        request.setTargetType(null);

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, request));

        assertEquals(FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(validatorRegistry, folderService, itemMapper);
    }

    @Test
    void shouldRejectAddWhenRequestOrTargetIdNull() {
        BizException nullRequest = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, null));
        BizException nullTarget = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(null, null)));

        assertEquals(FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode(), nullRequest.getCode());
        assertEquals("A10000", nullTarget.getCode());
        verifyNoInteractions(validatorRegistry, folderService);
    }

    @Test
    void shouldRejectAddWhenFolderNotOwnedOrMissing() {
        FavoriteFolder otherUserFolder = folder(20L, 2L);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L)))
                .thenReturn(Collections.singletonList(otherUserFolder));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, Collections.singletonList(20L))));

        assertEquals(FavoriteErrorCodeEnum.FOLDER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldRejectAddWhenSomeFoldersMissing() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Arrays.asList(20L, 30L)))
                .thenReturn(Collections.singletonList(folder20));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, Arrays.asList(20L, 30L))));

        assertEquals(FavoriteErrorCodeEnum.FOLDER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(itemMapper);
    }

    @Test
    void shouldRejectAddWhenLockReturnsNull() {
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L))).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID, addRequest(TARGET_ID, Collections.singletonList(20L))));

        assertEquals(FavoriteErrorCodeEnum.FOLDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectAddWhenFolderIdsExceedFolderLimit() {
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID,
                        addRequest(TARGET_ID, folderIds(FavoriteFolderService.MAX_FOLDER_COUNT + 1))));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper, countService, snowflakeId);
    }

    @Test
    void shouldRejectAddWhenFolderIdsContainsNull() {
        when(validatorRegistry.isFavoritable(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(true);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.addFavorite(USER_ID,
                        addRequest(TARGET_ID, Collections.singletonList((Long) null))));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    // ---------- remove ----------

    @Test
    void shouldRemoveFromAllFoldersWhenFolderIdsMissing() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID)).thenReturn(Collections.emptyList());
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(0L);

        FavoriteStatusVO result = favoriteService.removeFavorite(USER_ID, removeRequest(TARGET_ID, null));

        assertFalse(result.isFavorited());
        assertEquals(0L, result.getFavoriteCount());
        assertTrue(result.getFolderIds().isEmpty());
        verify(itemMapper).logicalDeleteByUserAndTarget(USER_ID, 1, TARGET_ID);
        verify(folderMapper, never()).selectByIdsForUpdate(any());
        verifyNoInteractions(validatorRegistry);
        verify(countService).evictAfterCommit(FavoriteTargetTypeEnum.VIDEO, TARGET_ID);
    }

    @Test
    void shouldRemoveFromAllFoldersWhenFolderIdsEmpty() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID)).thenReturn(null);
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(0L);

        FavoriteStatusVO result = favoriteService.removeFavorite(USER_ID,
                removeRequest(TARGET_ID, Collections.emptyList()));

        assertFalse(result.isFavorited());
        assertTrue(result.getFolderIds().isEmpty());
        verify(itemMapper).logicalDeleteByUserAndTarget(USER_ID, 1, TARGET_ID);
    }

    @Test
    void shouldRemoveOnlyFromSpecifiedFolders() {
        FavoriteFolder folder20 = folder(20L, USER_ID);
        FavoriteFolder folder30 = folder(30L, USER_ID);
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Arrays.asList(20L, 30L)))
                .thenReturn(Arrays.asList(folder20, folder30));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Collections.singletonList(DEFAULT_FOLDER_ID));
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(2L);

        FavoriteStatusVO result = favoriteService.removeFavorite(USER_ID,
                removeRequest(TARGET_ID, Arrays.asList(30L, 20L, 30L)));

        assertTrue(result.isFavorited());
        assertEquals(2L, result.getFavoriteCount());
        assertEquals(Collections.singletonList(DEFAULT_FOLDER_ID), result.getFolderIds());
        verify(itemMapper).logicalDeleteByFolderIdsAndTarget(USER_ID, Arrays.asList(20L, 30L), 1, TARGET_ID);
        verify(itemMapper, never()).logicalDeleteByUserAndTarget(any(), any(), any());
    }

    @Test
    void shouldNotValidateTargetWhenRemoving() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID)).thenReturn(Collections.emptyList());
        when(itemMapper.countDistinctUsersByTarget(1, TARGET_ID)).thenReturn(0L);

        favoriteService.removeFavorite(USER_ID, removeRequest(TARGET_ID, null));

        verifyNoInteractions(validatorRegistry);
    }

    @Test
    void shouldRejectRemoveWhenFolderNotOwnedOrMissing() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(folderMapper.selectByIdsForUpdate(Collections.singletonList(20L)))
                .thenReturn(Collections.singletonList(folder(20L, 2L)));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID,
                        removeRequest(TARGET_ID, Collections.singletonList(20L))));

        assertEquals(FavoriteErrorCodeEnum.FOLDER_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(itemMapper, countService);
    }

    @Test
    void shouldRejectRemoveWhenTargetTypeNull() {
        FavoriteRemoveRequest request = removeRequest(TARGET_ID, null);
        request.setTargetType(null);

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID, request));

        assertEquals(FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(folderService, itemMapper);
    }

    @Test
    void shouldRejectRemoveWhenRequestOrTargetIdNull() {
        BizException nullRequest = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID, null));
        BizException nullTarget = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID, removeRequest(null, null)));

        assertEquals(FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode(), nullRequest.getCode());
        assertEquals("A10000", nullTarget.getCode());
        verifyNoInteractions(folderService, itemMapper);
    }

    @Test
    void shouldRejectRemoveWhenFolderIdsExceedFolderLimit() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID,
                        removeRequest(TARGET_ID, folderIds(FavoriteFolderService.MAX_FOLDER_COUNT + 1))));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper, countService, validatorRegistry);
    }

    @Test
    void shouldRejectRemoveWhenFolderIdsContainsNull() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));

        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.removeFavorite(USER_ID,
                        removeRequest(TARGET_ID, Collections.singletonList((Long) null))));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderMapper, itemMapper);
    }

    // ---------- status ----------

    @Test
    void shouldReturnStatusWithCachedCountWhenFavorited() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID))
                .thenReturn(Arrays.asList(10L, 20L));
        when(countService.getCount(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(8L);

        FavoriteStatusVO result = favoriteService.getStatus(USER_ID, FavoriteTargetTypeEnum.VIDEO, TARGET_ID);

        assertTrue(result.isFavorited());
        assertEquals(8L, result.getFavoriteCount());
        assertEquals(Arrays.asList(10L, 20L), result.getFolderIds());
        verifyNoInteractions(validatorRegistry);
    }

    @Test
    void shouldReturnNotFavoritedStatusWhenNoFoldersContainTarget() {
        when(folderService.ensureDefaultFolder(USER_ID)).thenReturn(folder(DEFAULT_FOLDER_ID, USER_ID));
        when(itemMapper.selectFolderIdsByUserAndTarget(USER_ID, 1, TARGET_ID)).thenReturn(null);
        when(countService.getCount(FavoriteTargetTypeEnum.VIDEO, TARGET_ID)).thenReturn(0L);

        FavoriteStatusVO result = favoriteService.getStatus(USER_ID, FavoriteTargetTypeEnum.VIDEO, TARGET_ID);

        assertFalse(result.isFavorited());
        assertEquals(0L, result.getFavoriteCount());
        assertTrue(result.getFolderIds().isEmpty());
    }

    @Test
    void shouldRejectStatusWhenTargetTypeNull() {
        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.getStatus(USER_ID, null, TARGET_ID));

        assertEquals(FavoriteErrorCodeEnum.TARGET_TYPE_UNSUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(folderService, itemMapper, countService);
    }

    @Test
    void shouldRejectStatusWhenTargetIdNull() {
        BizException ex = assertThrows(BizException.class,
                () -> favoriteService.getStatus(USER_ID, FavoriteTargetTypeEnum.VIDEO, null));

        assertEquals("A10000", ex.getCode());
        verifyNoInteractions(folderService, itemMapper, countService);
    }

    private static FavoriteAddRequest addRequest(Long targetId, List<Long> folderIds) {
        FavoriteAddRequest request = new FavoriteAddRequest();
        request.setTargetType(FavoriteTargetTypeEnum.VIDEO);
        request.setTargetId(targetId);
        request.setFolderIds(folderIds);
        return request;
    }

    private static FavoriteRemoveRequest removeRequest(Long targetId, List<Long> folderIds) {
        FavoriteRemoveRequest request = new FavoriteRemoveRequest();
        request.setTargetType(FavoriteTargetTypeEnum.VIDEO);
        request.setTargetId(targetId);
        request.setFolderIds(folderIds);
        return request;
    }

    private static List<Long> folderIds(int count) {
        List<Long> ids = new ArrayList<>();
        for (long id = 1; id <= count; id++) {
            ids.add(id);
        }
        return ids;
    }

    private static FavoriteFolder folder(Long id, Long userId) {
        FavoriteFolder folder = new FavoriteFolder();
        folder.setId(id);
        folder.setUserId(userId);
        folder.setName("收藏夹" + id);
        folder.setVisibility(2);
        folder.setDefaultFlag(DEFAULT_FOLDER_ID.equals(id));
        folder.setSortOrder(0);
        return folder;
    }
}
