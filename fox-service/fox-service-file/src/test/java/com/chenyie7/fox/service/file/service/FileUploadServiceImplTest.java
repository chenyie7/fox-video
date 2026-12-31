package com.chenyie7.fox.service.file.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.framework.storage.StorageException;
import com.chenyie7.fox.framework.storage.StorageObjectInfo;
import com.chenyie7.fox.framework.storage.StoragePart;
import com.chenyie7.fox.framework.storage.StorageService;
import com.chenyie7.fox.service.file.config.FileUploadProperties;
import com.chenyie7.fox.service.file.constant.FileUploadStatus;
import com.chenyie7.fox.service.file.dto.CompletePartRequest;
import com.chenyie7.fox.service.file.dto.CompleteUploadRequest;
import com.chenyie7.fox.service.file.dto.InitUploadRequest;
import com.chenyie7.fox.service.file.dto.SignPartsRequest;
import com.chenyie7.fox.service.file.entity.FileUploadTask;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.file.mapper.FileUploadTaskMapper;
import com.chenyie7.fox.service.file.vo.CompleteUploadVO;
import com.chenyie7.fox.service.file.vo.InitUploadVO;
import com.chenyie7.fox.service.file.vo.SignPartsVO;
import com.chenyie7.fox.service.file.vo.UploadedPartVO;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import me.ahoo.cosid.snowflake.SnowflakeId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link FileUploadServiceImpl} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@ExtendWith(MockitoExtension.class)
class FileUploadServiceImplTest {

    private static final long MB = 1024L * 1024L;

    private static final long GB = 1024L * MB;

    private static final long USER_ID = 100L;

    private static final long OTHER_USER_ID = 200L;

    private static final long FILE_ID = 123456789L;

    private static final String UPLOAD_ID = "upload-1";

    private static final String FILE_NO = "0123456789abcdef0123456789abcdef";

    private static final String STORAGE_PATH = "VIDEO_SOURCE/2026/12/" + FILE_NO + ".mp4";

    private static final String RESOURCE_PATH = "/" + STORAGE_PATH;

    private static final int PREFIX_MAX_BYTES = 64 * 1024;

    private static final byte[] PREFIX_BYTES = {1, 2, 3};

    private static final Instant NOW = Instant.parse("2026-12-25T10:00:00Z");

    @Mock
    private FileUploadTaskMapper taskMapper;

    @Mock
    private StorageService storageService;

    @Mock
    private FileTypeDetector fileTypeDetector;

    @Mock
    private SnowflakeId snowflakeId;

    @Mock
    private FileNoGenerator fileNoGenerator;

    private FileUploadProperties properties;

    private Clock clock;

    private FileUploadService fileUploadService;

    @BeforeEach
    void setUp() {
        properties = new FileUploadProperties();
        clock = Clock.fixed(NOW, ZoneOffset.UTC);
        fileUploadService = new FileUploadServiceImpl(taskMapper, storageService, fileTypeDetector,
                properties, snowflakeId, fileNoGenerator, clock);
        lenient().when(fileNoGenerator.generate()).thenReturn(FILE_NO);
        lenient().when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(1);
    }

    // ---------- init ----------

    @Test
    void shouldInitTenMegabyteVideoWithTwoPartsAndGeneratedPath() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "holiday.mp4", 10 * MB);

        InitUploadVO vo = fileUploadService.initUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        assertEquals(5 * MB, vo.getPartSize());
        assertEquals(2, vo.getPartCount());
        ArgumentCaptor<FileUploadTask> captor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).insert(captor.capture());
        FileUploadTask task = captor.getValue();
        assertEquals(FILE_ID, task.getId());
        assertEquals(USER_ID, task.getUserId());
        assertEquals("VIDEO_SOURCE", task.getScene());
        assertEquals("holiday.mp4", task.getFileName());
        assertEquals("video/mp4", task.getContentType());
        assertEquals(10 * MB, task.getFileSize());
        assertEquals(STORAGE_PATH, task.getStoragePath());
        assertEquals(UPLOAD_ID, task.getUploadId());
        assertEquals(5 * MB, task.getPartSize());
        assertEquals(2, task.getPartCount());
        assertEquals(FileUploadStatus.UPLOADING, task.getStatus());
        assertEquals(LocalDateTime.now(clock).plusHours(24), task.getExpireTime());
    }

    @Test
    void shouldInitOneMegabyteImageWithSinglePart() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        String avatarPath = "AVATAR/2026/12/" + FILE_NO + ".jpg";
        when(storageService.createMultipartUpload(avatarPath, "image/jpeg")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("AVATAR", "avatar.jpg", MB);

        InitUploadVO vo = fileUploadService.initUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        assertEquals(5 * MB, vo.getPartSize());
        assertEquals(1, vo.getPartCount());
        ArgumentCaptor<FileUploadTask> captor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).insert(captor.capture());
        assertEquals(avatarPath, captor.getValue().getStoragePath());
        assertEquals("AVATAR", captor.getValue().getScene());
    }

    @Test
    void shouldCalculatePartSizeAndCountWithinLimitsForFiftyGigabyteVideo() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "movie.mp4", 50 * GB);

        InitUploadVO vo = fileUploadService.initUpload(USER_ID, request);

        assertEquals(52 * MB, vo.getPartSize());
        assertEquals(985, vo.getPartCount());
        assertTrue(vo.getPartSize() >= 5 * MB);
        assertTrue(vo.getPartSize() <= 5 * GB);
        assertTrue(vo.getPartCount() <= 1000);
    }

    @Test
    void shouldAcceptFileExactlyAtSceneMaxSize() {
        String coverPath = "VIDEO_COVER/2026/12/" + FILE_NO + ".jpg";
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(coverPath, "image/jpeg")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_COVER", "cover.jpg", 5 * MB);

        InitUploadVO vo = fileUploadService.initUpload(USER_ID, request);

        assertEquals(1, vo.getPartCount());
        assertEquals(5 * MB, vo.getPartSize());
    }

    @Test
    void shouldRejectUnsupportedScene() {
        InitUploadRequest request = initRequest("UNKNOWN", "a.mp4", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.SCENE_NOT_SUPPORTED.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldRejectUnsupportedExtension() {
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "movie.avi", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldRejectFileNameWithoutExtension() {
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "movie", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectBlankFileName() {
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "   ", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.FILE_NAME_INVALID.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectExtensionWithoutConfiguredContentType() {
        properties.getExtensionContentTypes().remove("mp4");
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "holiday.mp4", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldUseFirstNonBlankConfiguredContentTypeWhenInitiatingUpload() {
        properties.getExtensionContentTypes().put("mp4", Arrays.asList("  ", "Video/MP4; charset=utf-8"));
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "holiday.mp4", 10 * MB);

        fileUploadService.initUpload(USER_ID, request);

        ArgumentCaptor<FileUploadTask> captor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).insert(captor.capture());
        assertEquals("video/mp4", captor.getValue().getContentType());
        verify(storageService).createMultipartUpload(STORAGE_PATH, "video/mp4");
    }

    @Test
    void shouldRejectFileExceedingSceneMaxSize() {
        InitUploadRequest request = initRequest("VIDEO_COVER", "cover.jpg", 5 * MB + 1);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.FILE_TOO_LARGE.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldRejectNonPositiveFileSize() {
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "video.mp4", 0);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.FILE_SIZE_INVALID.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldNormalizeUppercaseExtensionAndUseCanonicalContentType() {
        String webmPath = "VIDEO_SOURCE/2026/12/" + FILE_NO + ".webm";
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(webmPath, "video/webm")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "CLIP.WEBM", 10 * MB);

        InitUploadVO vo = fileUploadService.initUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        ArgumentCaptor<FileUploadTask> captor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).insert(captor.capture());
        assertEquals("CLIP.WEBM", captor.getValue().getFileName());
        assertEquals("video/webm", captor.getValue().getContentType());
        assertEquals(webmPath, captor.getValue().getStoragePath());
        verify(storageService).createMultipartUpload(webmPath, "video/webm");
    }

    @Test
    void shouldRejectMovVideoSourceExtension() {
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "CLIP.MOV", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.EXTENSION_NOT_ALLOWED.getCode(), ex.getCode());
        verifyNoInteractions(storageService, taskMapper);
    }

    @Test
    void shouldStoreBaseNameAndNeverUseClientPathInStoragePath() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4")).thenReturn(UPLOAD_ID);
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "../../evil/../../holiday.mp4", 10 * MB);

        fileUploadService.initUpload(USER_ID, request);

        ArgumentCaptor<FileUploadTask> captor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).insert(captor.capture());
        assertEquals("holiday.mp4", captor.getValue().getFileName());
        assertEquals(STORAGE_PATH, captor.getValue().getStoragePath());
        assertFalse(captor.getValue().getStoragePath().contains("evil"));
    }

    @Test
    void shouldThrowStorageErrorAndNotInsertWhenCreateMultipartFails() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4"))
                .thenThrow(new StorageException("storage down", null));
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "holiday.mp4", 10 * MB);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.initUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(taskMapper, never()).insert(any(FileUploadTask.class));
    }

    @Test
    void shouldAbortCreatedUploadWhenTaskInsertFails() {
        when(snowflakeId.generate()).thenReturn(FILE_ID);
        when(storageService.createMultipartUpload(STORAGE_PATH, "video/mp4")).thenReturn(UPLOAD_ID);
        when(taskMapper.insert(any(FileUploadTask.class))).thenThrow(new RuntimeException("db down"));
        InitUploadRequest request = initRequest("VIDEO_SOURCE", "holiday.mp4", 10 * MB);

        assertThrows(RuntimeException.class, () -> fileUploadService.initUpload(USER_ID, request));

        verify(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);
    }

    // ---------- sign parts ----------

    @Test
    void shouldReturnSignedUrlsForRequestedParts() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.presignUploadPart(STORAGE_PATH, UPLOAD_ID, 1, Duration.ofMinutes(15)))
                .thenReturn("https://storage.local/part-1");
        when(storageService.presignUploadPart(STORAGE_PATH, UPLOAD_ID, 2, Duration.ofMinutes(15)))
                .thenReturn("https://storage.local/part-2");
        SignPartsRequest request = signRequest(Arrays.asList(2, 1));

        SignPartsVO vo = fileUploadService.signParts(USER_ID, request);

        assertEquals(900L, vo.getExpiresInSeconds());
        assertEquals(2, vo.getParts().size());
        assertEquals(2, vo.getParts().get(0).getPartNumber());
        assertEquals("https://storage.local/part-2", vo.getParts().get(0).getUploadUrl());
        assertEquals(1, vo.getParts().get(1).getPartNumber());
        assertEquals("https://storage.local/part-1", vo.getParts().get(1).getUploadUrl());
    }

    @Test
    void shouldRejectPartNumberBelowOneWhenSigning() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Collections.singletonList(0));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.INVALID_PART_NUMBER.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectPartNumberAbovePartCountWhenSigning() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Collections.singletonList(3));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.INVALID_PART_NUMBER.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectDuplicatePartNumbersWhenSigning() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Arrays.asList(1, 1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.DUPLICATE_PART_NUMBER.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectEmptyPartNumbersWhenSigning() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Collections.emptyList());

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.SIGN_PART_LIST_EMPTY.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectSigningWhenTaskExpired() {
        FileUploadTask task = uploadingTask();
        task.setExpireTime(LocalDateTime.now(clock));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_EXPIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldAllowSigningBeforeExpireTime() {
        FileUploadTask task = uploadingTask();
        task.setExpireTime(LocalDateTime.now(clock).plusSeconds(1));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        when(storageService.presignUploadPart(STORAGE_PATH, UPLOAD_ID, 1, Duration.ofMinutes(15)))
                .thenReturn("https://storage.local/part-1");
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        SignPartsVO vo = fileUploadService.signParts(USER_ID, request);

        assertEquals(1, vo.getParts().size());
    }

    @Test
    void shouldRejectSigningWhenTaskNotFound() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(null);
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectSigningWhenTaskOwnedByAnotherUser() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(OTHER_USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @ParameterizedTest
    @CsvSource({"2,A17012", "3,A17011", "4,A17013", "9,A17018"})
    void shouldRejectSigningWhenTaskNotUploading(int status, String expectedCode) {
        FileUploadTask task = uploadingTask();
        task.setStatus(status);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(expectedCode, ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldThrowStorageErrorWhenSigningPartFails() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.presignUploadPart(anyString(), anyString(), anyInt(), any(Duration.class)))
                .thenThrow(new StorageException("presign fail", null));
        SignPartsRequest request = signRequest(Collections.singletonList(1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
    }

    @Test
    void shouldAcceptNullFreeMultiplePartNumbersAndReturnSameCount() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.presignUploadPart(anyString(), anyString(), eq(1), any(Duration.class)))
                .thenReturn("https://storage.local/part-1");
        when(storageService.presignUploadPart(anyString(), anyString(), eq(2), any(Duration.class)))
                .thenReturn("https://storage.local/part-2");
        SignPartsRequest request = signRequest(Arrays.asList(1, 2));

        SignPartsVO vo = fileUploadService.signParts(USER_ID, request);

        assertEquals(2, vo.getParts().size());
        assertEquals("https://storage.local/part-1", vo.getParts().get(0).getUploadUrl());
        assertEquals("https://storage.local/part-2", vo.getParts().get(1).getUploadUrl());
    }

    // ---------- list parts ----------

    @Test
    void shouldReturnUploadedPartsSortedFromStorage() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        List<StoragePart> storageParts = new ArrayList<>();
        storageParts.add(new StoragePart(2, "etag-2", 2048L));
        storageParts.add(new StoragePart(1, "etag-1", 1024L));
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID)).thenReturn(storageParts);

        List<UploadedPartVO> parts = fileUploadService.listParts(USER_ID, FILE_NO);

        assertEquals(2, parts.size());
        assertEquals(1, parts.get(0).getPartNumber());
        assertEquals("etag-1", parts.get(0).getEtag());
        assertEquals(1024L, parts.get(0).getSize());
        assertEquals(2, parts.get(1).getPartNumber());
        assertEquals("etag-2", parts.get(1).getEtag());
        assertEquals(2048L, parts.get(1).getSize());
    }

    @Test
    void shouldRejectListingPartsWhenTaskExpired() {
        FileUploadTask task = uploadingTask();
        task.setExpireTime(LocalDateTime.now(clock).minusSeconds(1));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.listParts(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_EXPIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @ParameterizedTest
    @CsvSource({"2,A17012", "3,A17011", "4,A17013"})
    void shouldRejectListingPartsWhenTaskNotUploading(int status, String expectedCode) {
        FileUploadTask task = uploadingTask();
        task.setStatus(status);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.listParts(USER_ID, FILE_NO));

        assertEquals(expectedCode, ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectListingPartsWhenTaskOwnedByAnotherUser() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());

        BizException ex = assertThrows(BizException.class,
                () -> fileUploadService.listParts(OTHER_USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectListingPartsWhenTaskNotFound() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.listParts(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldThrowStorageErrorWhenListingPartsFails() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID)).thenThrow(new StorageException("list fail", null));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.listParts(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
    }

    // ---------- complete ----------

    @Test
    @SuppressWarnings("unchecked")
    void shouldCompleteUploadVerifySizeAndReturnResourcePathAndAccessUrl() {
        stubActualParts();
        stubDetection();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        when(storageService.presignGetUrl(STORAGE_PATH, Duration.ofHours(2))).thenReturn("https://storage.local/get");
        CompleteUploadRequest request = completeRequest(part(2, "etag-2"), part(1, "etag-1"));

        CompleteUploadVO vo = fileUploadService.completeUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        assertEquals(RESOURCE_PATH, vo.getResourcePath());
        assertEquals("https://storage.local/get", vo.getAccessUrl());
        verify(storageService).readObjectPrefix(STORAGE_PATH, PREFIX_MAX_BYTES);
        verify(fileTypeDetector).detect(PREFIX_BYTES);
        ArgumentCaptor<List<StoragePart>> partsCaptor = ArgumentCaptor.forClass(List.class);
        verify(storageService).completeMultipartUpload(eq(STORAGE_PATH), eq(UPLOAD_ID), partsCaptor.capture());
        List<StoragePart> completedParts = partsCaptor.getValue();
        assertEquals(2, completedParts.size());
        assertEquals(1, completedParts.get(0).getPartNumber());
        assertEquals("etag-1", completedParts.get(0).getEtag());
        assertEquals(2, completedParts.get(1).getPartNumber());
        assertEquals("etag-2", completedParts.get(1).getEtag());
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FILE_ID, taskCaptor.getValue().getId());
        assertEquals(FileUploadStatus.COMPLETED, taskCaptor.getValue().getStatus());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldMatchQuotedEtagCaseInsensitivelyAndUseActualEtag() {
        List<StoragePart> actual = Arrays.asList(
                new StoragePart(1, "abc123", 5 * MB),
                new StoragePart(2, "def456", 5 * MB));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID)).thenReturn(actual);
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        stubDetection();
        when(storageService.presignGetUrl(STORAGE_PATH, Duration.ofHours(2))).thenReturn("https://storage.local/get");
        CompleteUploadRequest request = completeRequest(part(1, "\"ABC123\""), part(2, "\"def456\""));

        CompleteUploadVO vo = fileUploadService.completeUpload(USER_ID, request);

        assertEquals(RESOURCE_PATH, vo.getResourcePath());
        assertEquals("https://storage.local/get", vo.getAccessUrl());
        ArgumentCaptor<List<StoragePart>> partsCaptor = ArgumentCaptor.forClass(List.class);
        verify(storageService).completeMultipartUpload(eq(STORAGE_PATH), eq(UPLOAD_ID), partsCaptor.capture());
        assertEquals("abc123", partsCaptor.getValue().get(0).getEtag());
        assertEquals("def456", partsCaptor.getValue().get(1).getEtag());
    }

    @Test
    void shouldRejectCompleteWhenPartMissingFromRequest() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.PARTS_MISSING.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectCompleteWhenRequestPartsEmpty() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest();

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.COMPLETE_PARTS_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenPartNumberOutOfRange() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(3, "etag-3"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.INVALID_PART_NUMBER.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenPartNumberDuplicated() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(1, "etag-1"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.DUPLICATE_PART_NUMBER.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenEtagBlank() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "   "));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.PART_ETAG_REQUIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenActualPartNotUploaded() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID))
                .thenReturn(Collections.singletonList(new StoragePart(1, "etag-1", 5 * MB)));
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.PART_NOT_UPLOADED.getCode(), ex.getCode());
        verify(storageService, never()).completeMultipartUpload(anyString(), anyString(), anyList());
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectCompleteWhenEtagDoesNotMatchActual() {
        stubActualParts();
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "wrong-etag"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.PART_ETAG_NOT_MATCHED.getCode(), ex.getCode());
        verify(storageService, never()).completeMultipartUpload(anyString(), anyString(), anyList());
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldMarkFailedRemoveObjectAndRejectWhenActualSizeMismatch() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(9 * MB, "object-etag"));
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.FILE_SIZE_MISMATCH.getCode(), ex.getCode());
        verify(storageService).removeObject(STORAGE_PATH);
        verify(storageService, never()).readObjectPrefix(anyString(), anyInt());
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.FAILED, taskCaptor.getValue().getStatus());
        verify(storageService, never()).presignGetUrl(anyString(), any(Duration.class));
    }

    @Test
    void shouldMarkFailedRemoveObjectAndRejectWhenDetectedTypeMismatch() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        when(storageService.readObjectPrefix(STORAGE_PATH, PREFIX_MAX_BYTES)).thenReturn(PREFIX_BYTES);
        when(fileTypeDetector.detect(PREFIX_BYTES)).thenReturn("image/png");
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.CONTENT_TYPE_MISMATCH.getCode(), ex.getCode());
        verify(storageService).removeObject(STORAGE_PATH);
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.FAILED, taskCaptor.getValue().getStatus());
        verify(storageService, never()).presignGetUrl(anyString(), any(Duration.class));
    }

    @Test
    void shouldMarkFailedRemoveObjectAndRejectWhenReadingPrefixFails() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        when(storageService.readObjectPrefix(STORAGE_PATH, PREFIX_MAX_BYTES))
                .thenThrow(new StorageException("read fail", null));
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(storageService).removeObject(STORAGE_PATH);
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.FAILED, taskCaptor.getValue().getStatus());
        verify(storageService, never()).presignGetUrl(anyString(), any(Duration.class));
    }

    @Test
    void shouldReturnSameSuccessResultWithoutCompletingAgainWhenTaskAlreadyCompleted() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.COMPLETED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        when(storageService.presignGetUrl(STORAGE_PATH, Duration.ofHours(2))).thenReturn("https://storage.local/get");
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        CompleteUploadVO vo = fileUploadService.completeUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        assertEquals(RESOURCE_PATH, vo.getResourcePath());
        assertEquals("https://storage.local/get", vo.getAccessUrl());
        verify(storageService, never()).completeMultipartUpload(anyString(), anyString(), anyList());
        verify(storageService, never()).listParts(anyString(), anyString());
        verify(storageService, never()).readObjectPrefix(anyString(), anyInt());
        verifyNoInteractions(fileTypeDetector);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectCompletedResultWhenStoragePathInvalid() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.COMPLETED);
        task.setStoragePath("../evil.mp4");
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(storageService, never()).presignGetUrl(anyString(), any(Duration.class));
    }

    @Test
    void shouldRejectCompleteWhenTaskCancelled() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.CANCELLED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_CANCELLED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenTaskFailed() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.FAILED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_FAILED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenTaskExpired() {
        FileUploadTask task = uploadingTask();
        task.setExpireTime(LocalDateTime.now(clock));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_EXPIRED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenTaskOwnedByAnotherUser() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class,
                () -> fileUploadService.completeUpload(OTHER_USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectCompleteWhenTaskNotFound() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(null);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldKeepTaskUploadingWhenStorageCompleteFails() {
        stubActualParts();
        org.mockito.Mockito.doThrow(new StorageException("complete fail", null))
                .when(storageService).completeMultipartUpload(eq(STORAGE_PATH), eq(UPLOAD_ID), anyList());
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectCompleteWhenUploadSessionNoLongerExists() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID))
                .thenThrow(new StorageException("NoSuchUpload", "gone", null));
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.UPLOAD_SESSION_NOT_FOUND.getCode(), ex.getCode());
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    // ---------- abort ----------

    @Test
    void shouldAbortUploadingTaskAndMarkCancelled() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        verify(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FILE_ID, taskCaptor.getValue().getId());
        assertEquals(FileUploadStatus.CANCELLED, taskCaptor.getValue().getStatus());
    }

    @Test
    void shouldReturnSuccessWithoutCallingStorageWhenTaskAlreadyCancelled() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.CANCELLED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectAbortWhenTaskCompleted() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.COMPLETED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.abortUpload(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_COMPLETED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectAbortWhenTaskFailed() {
        FileUploadTask task = uploadingTask();
        task.setStatus(FileUploadStatus.FAILED);
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.abortUpload(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_FAILED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectAbortWhenTaskOwnedByAnotherUser() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());

        BizException ex = assertThrows(BizException.class,
                () -> fileUploadService.abortUpload(OTHER_USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_FORBIDDEN.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldRejectAbortWhenTaskNotFound() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(null);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.abortUpload(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void shouldMarkCancelledWhenStorageUploadAlreadyGone() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        org.mockito.Mockito.doThrow(new StorageException("NoSuchUpload", "gone", null))
                .when(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.CANCELLED, taskCaptor.getValue().getStatus());
    }

    @Test
    void shouldKeepUploadingWhenAbortStorageFails() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        org.mockito.Mockito.doThrow(new StorageException("abort fail", null))
                .when(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.abortUpload(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(taskMapper, never()).updateById(any(FileUploadTask.class));
    }

    @Test
    void shouldAllowAbortOfExpiredUploadingTaskToCleanParts() {
        FileUploadTask task = uploadingTask();
        task.setExpireTime(LocalDateTime.now(clock).minusHours(1));
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task);

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        verify(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.CANCELLED, taskCaptor.getValue().getStatus());
    }

    @Test
    void shouldRejectSigningWhenPartNumberCountExceedsBatchLimit() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        SignPartsRequest request = signRequest(Collections.nCopies(1001, 1));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.signParts(USER_ID, request));

        assertEquals(FileErrorCodeEnum.SIGN_PARTS_EXCEEDED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldRejectCompleteWhenPartCountExceedsBatchLimit() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        CompleteUploadRequest request = completeRequest();
        request.setParts(Collections.nCopies(1001, part(1, "etag-1")));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.COMPLETE_PARTS_EXCEEDED.getCode(), ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void shouldReturnIdempotentResultWhenCompleteConflictAndTaskAlreadyCompleted() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        stubDetection();
        when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(0);
        FileUploadTask completed = uploadingTask();
        completed.setStatus(FileUploadStatus.COMPLETED);
        completed.setVersion(1);
        when(taskMapper.selectById(FILE_ID)).thenReturn(completed);
        when(storageService.presignGetUrl(STORAGE_PATH, Duration.ofHours(2))).thenReturn("https://storage.local/get");
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        CompleteUploadVO vo = fileUploadService.completeUpload(USER_ID, request);

        assertEquals(FILE_NO, vo.getFileNo());
        assertEquals(RESOURCE_PATH, vo.getResourcePath());
        assertEquals("https://storage.local/get", vo.getAccessUrl());
    }

    @Test
    void shouldRemoveMergedObjectAndRejectWhenCompleteConflictAndTaskCancelled() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenReturn(new StorageObjectInfo(10 * MB, "object-etag"));
        stubDetection();
        when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(0);
        FileUploadTask cancelled = uploadingTask();
        cancelled.setStatus(FileUploadStatus.CANCELLED);
        cancelled.setVersion(1);
        when(taskMapper.selectById(FILE_ID)).thenReturn(cancelled);
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.TASK_CANCELLED.getCode(), ex.getCode());
        verify(storageService).removeObject(STORAGE_PATH);
    }

    @Test
    void shouldMarkFailedAndRemoveObjectWhenStatObjectFails() {
        stubActualParts();
        when(storageService.statObject(STORAGE_PATH)).thenThrow(new StorageException("stat fail", null));
        CompleteUploadRequest request = completeRequest(part(1, "etag-1"), part(2, "etag-2"));

        BizException ex = assertThrows(BizException.class, () -> fileUploadService.completeUpload(USER_ID, request));

        assertEquals(FileErrorCodeEnum.STORAGE_ERROR.getCode(), ex.getCode());
        verify(storageService).removeObject(STORAGE_PATH);
        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper).updateById(taskCaptor.capture());
        assertEquals(FileUploadStatus.FAILED, taskCaptor.getValue().getStatus());
    }

    @Test
    void shouldRetryOptimisticLockUpdateWhenVersionConflicts() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(0, 1);
        FileUploadTask latest = uploadingTask();
        latest.setVersion(1);
        when(taskMapper.selectById(FILE_ID)).thenReturn(latest);

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        ArgumentCaptor<FileUploadTask> taskCaptor = ArgumentCaptor.forClass(FileUploadTask.class);
        verify(taskMapper, org.mockito.Mockito.times(2)).updateById(taskCaptor.capture());
        FileUploadTask retriedUpdate = taskCaptor.getAllValues().get(1);
        assertEquals(FileUploadStatus.CANCELLED, retriedUpdate.getStatus());
        assertEquals(Integer.valueOf(1), retriedUpdate.getVersion());
    }

    @Test
    void shouldReturnSuccessWhenAbortConflictAndTaskAlreadyCancelled() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(0);
        FileUploadTask cancelled = uploadingTask();
        cancelled.setStatus(FileUploadStatus.CANCELLED);
        cancelled.setVersion(1);
        when(taskMapper.selectById(FILE_ID)).thenReturn(cancelled);

        fileUploadService.abortUpload(USER_ID, FILE_NO);

        verify(storageService).abortMultipartUpload(STORAGE_PATH, UPLOAD_ID);
    }

    @Test
    void shouldRejectAbortWhenConflictAndTaskAlreadyCompleted() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(taskMapper.updateById(any(FileUploadTask.class))).thenReturn(0);
        FileUploadTask completed = uploadingTask();
        completed.setStatus(FileUploadStatus.COMPLETED);
        completed.setVersion(1);
        when(taskMapper.selectById(FILE_ID)).thenReturn(completed);

        BizException ex = assertThrows(BizException.class,
                () -> fileUploadService.abortUpload(USER_ID, FILE_NO));

        assertEquals(FileErrorCodeEnum.TASK_COMPLETED.getCode(), ex.getCode());
    }

    private void stubActualParts() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(uploadingTask());
        when(storageService.listParts(STORAGE_PATH, UPLOAD_ID)).thenReturn(Arrays.asList(
                new StoragePart(2, "etag-2", 5 * MB),
                new StoragePart(1, "etag-1", 5 * MB)));
    }

    private void stubDetection() {
        when(storageService.readObjectPrefix(STORAGE_PATH, PREFIX_MAX_BYTES)).thenReturn(PREFIX_BYTES);
        when(fileTypeDetector.detect(PREFIX_BYTES)).thenReturn("video/mp4");
    }

    private FileUploadTask uploadingTask() {
        FileUploadTask task = new FileUploadTask();
        task.setId(FILE_ID);
        task.setFileNo(FILE_NO);
        task.setUserId(USER_ID);
        task.setScene("VIDEO_SOURCE");
        task.setFileName("holiday.mp4");
        task.setContentType("video/mp4");
        task.setFileSize(10 * MB);
        task.setStoragePath(STORAGE_PATH);
        task.setUploadId(UPLOAD_ID);
        task.setPartSize(5 * MB);
        task.setPartCount(2);
        task.setStatus(FileUploadStatus.UPLOADING);
        task.setExpireTime(LocalDateTime.now(clock).plusHours(24));
        task.setVersion(0);
        return task;
    }

    private InitUploadRequest initRequest(String scene, String fileName, long size) {
        InitUploadRequest request = new InitUploadRequest();
        request.setScene(scene);
        request.setFileName(fileName);
        request.setSize(size);
        return request;
    }

    private SignPartsRequest signRequest(List<Integer> partNumbers) {
        SignPartsRequest request = new SignPartsRequest();
        request.setFileNo(FILE_NO);
        request.setPartNumbers(partNumbers);
        return request;
    }

    private CompleteUploadRequest completeRequest(CompletePartRequest... parts) {
        CompleteUploadRequest request = new CompleteUploadRequest();
        request.setFileNo(FILE_NO);
        request.setParts(Arrays.asList(parts));
        return request;
    }

    private CompletePartRequest part(int partNumber, String etag) {
        CompletePartRequest part = new CompletePartRequest();
        part.setPartNumber(partNumber);
        part.setEtag(etag);
        return part;
    }
}
