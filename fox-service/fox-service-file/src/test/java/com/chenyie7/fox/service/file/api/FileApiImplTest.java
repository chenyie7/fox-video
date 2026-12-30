package com.chenyie7.fox.service.file.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.file.constant.FileUploadStatus;
import com.chenyie7.fox.service.file.entity.FileUploadTask;
import com.chenyie7.fox.service.file.exception.FileErrorCodeEnum;
import com.chenyie7.fox.service.file.mapper.FileUploadTaskMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link FileApiImpl} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@ExtendWith(MockitoExtension.class)
class FileApiImplTest {

    private static final long USER_ID = 100L;

    private static final long OTHER_USER_ID = 200L;

    private static final String FILE_NO = "0123456789abcdef0123456789abcdef";

    private static final String STORAGE_PATH = "VIDEO_SOURCE/2026/12/" + FILE_NO + ".mp4";

    @Mock
    private FileUploadTaskMapper taskMapper;

    private FileApiImpl fileApi;

    @BeforeEach
    void setUp() {
        fileApi = new FileApiImpl(taskMapper);
    }

    @Test
    void shouldReturnCompletedFileFieldsWhenFileOwnedByUserAndSceneMatches() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.COMPLETED));

        CompletedFileVO result = fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE");

        assertEquals(FILE_NO, result.getFileNo());
        assertEquals(STORAGE_PATH, result.getStoragePath());
        assertEquals("video/mp4", result.getContentType());
        assertEquals(1024L, result.getFileSize());
    }

    @Test
    void shouldRejectBlankFileNoAsNotFoundWithoutQuerying() {
        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, "  ", "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_FOUND.getCode(), ex.getCode());
        verifyNoInteractions(taskMapper);
    }

    @Test
    void shouldRejectMissingFileAsNotFound() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(null);

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_FOUND.getCode(), ex.getCode());
        assertEquals("文件不存在", ex.getMessage());
    }

    @Test
    void shouldRejectOtherUsersFileAsNotFoundToAvoidLeakingExistence() {
        when(taskMapper.selectByFileNo(FILE_NO))
                .thenReturn(task(OTHER_USER_ID, "VIDEO_SOURCE", FileUploadStatus.COMPLETED));

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_FOUND.getCode(), ex.getCode());
        assertEquals("文件不存在", ex.getMessage());
    }

    @Test
    void shouldRejectSceneMismatch() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.COMPLETED));

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_COVER"));

        assertEquals(FileErrorCodeEnum.SCENE_MISMATCH.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectUploadingFileAsNotCompleted() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.UPLOADING));

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_COMPLETED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectCancelledFileAsNotCompleted() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.CANCELLED));

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_COMPLETED.getCode(), ex.getCode());
    }

    @Test
    void shouldRejectFailedFileAsNotCompleted() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.FAILED));

        BizException ex = assertThrows(BizException.class,
                () -> fileApi.getCompletedFile(USER_ID, FILE_NO, "VIDEO_SOURCE"));

        assertEquals(FileErrorCodeEnum.FILE_NOT_COMPLETED.getCode(), ex.getCode());
    }

    @Test
    void shouldTrimFileNoBeforeQuerying() {
        when(taskMapper.selectByFileNo(FILE_NO)).thenReturn(task(USER_ID, "VIDEO_SOURCE", FileUploadStatus.COMPLETED));

        fileApi.getCompletedFile(USER_ID, "  " + FILE_NO + "  ", "VIDEO_SOURCE");

        verify(taskMapper).selectByFileNo(FILE_NO);
    }

    private FileUploadTask task(Long userId, String scene, int status) {
        FileUploadTask task = new FileUploadTask();
        task.setId(1L);
        task.setFileNo(FILE_NO);
        task.setUserId(userId);
        task.setScene(scene);
        task.setStoragePath(STORAGE_PATH);
        task.setContentType("video/mp4");
        task.setFileSize(1024L);
        task.setStatus(status);
        return task;
    }
}
