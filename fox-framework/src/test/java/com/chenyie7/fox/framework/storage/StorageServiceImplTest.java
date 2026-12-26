package com.chenyie7.fox.framework.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.minio.AbortMultipartUploadArgs;
import io.minio.CompleteMultipartUploadArgs;
import io.minio.CreateMultipartUploadArgs;
import io.minio.CreateMultipartUploadResponse;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.ListPartsArgs;
import io.minio.ListPartsResponse;
import io.minio.MinioAsyncClient;
import io.minio.ObjectWriteResponse;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import io.minio.messages.InitiateMultipartUploadResult;
import io.minio.messages.ListPartsResult;
import io.minio.messages.Part;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link StorageServiceImpl} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@ExtendWith(MockitoExtension.class)
class StorageServiceImplTest {

    private static final String BUCKET = "test-bucket";

    private static final String OBJECT_KEY = "VIDEO_SOURCE/2026/12/100.mp4";

    @Mock
    private MinioAsyncClient storageClient;

    private StorageService storageService;

    @BeforeEach
    void setUp() {
        StorageProperties properties = new StorageProperties();
        properties.setBucket(BUCKET);
        storageService = new StorageServiceImpl(storageClient, properties);
    }

    @Test
    void shouldReturnUploadIdWhenCreateMultipartUpload() {
        InitiateMultipartUploadResult result = mock(InitiateMultipartUploadResult.class);
        when(result.uploadId()).thenReturn("upload-1");
        CreateMultipartUploadResponse response = mock(CreateMultipartUploadResponse.class);
        when(response.result()).thenReturn(result);
        when(storageClient.createMultipartUpload(any(CreateMultipartUploadArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(response));

        String uploadId = storageService.createMultipartUpload(OBJECT_KEY, "video/mp4");

        assertEquals("upload-1", uploadId);
        ArgumentCaptor<CreateMultipartUploadArgs> captor = ArgumentCaptor.forClass(CreateMultipartUploadArgs.class);
        verify(storageClient).createMultipartUpload(captor.capture());
        assertEquals(BUCKET, captor.getValue().bucket());
        assertEquals(OBJECT_KEY, captor.getValue().object());
        assertEquals("video/mp4", captor.getValue().headers().getFirst(Http.Headers.CONTENT_TYPE));
    }

    @Test
    void shouldBuildPresignedPutUrlWithUploadIdAndPartNumberWhenSigningPart() throws Exception {
        when(storageClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("https://storage.local/put?partNumber=3");

        String url = storageService.presignUploadPart(OBJECT_KEY, "upload-1", 3, Duration.ofMinutes(15));

        assertEquals("https://storage.local/put?partNumber=3", url);
        ArgumentCaptor<GetPresignedObjectUrlArgs> captor = ArgumentCaptor.forClass(GetPresignedObjectUrlArgs.class);
        verify(storageClient).getPresignedObjectUrl(captor.capture());
        GetPresignedObjectUrlArgs args = captor.getValue();
        assertEquals(Http.Method.PUT, args.method());
        assertEquals(BUCKET, args.bucket());
        assertEquals(OBJECT_KEY, args.object());
        assertEquals(900, args.expiry());
        assertEquals("upload-1", args.extraQueryParams().getFirst("uploadId"));
        assertEquals("3", args.extraQueryParams().getFirst("partNumber"));
    }

    @Test
    void shouldBuildPresignedGetUrlWithGivenExpiry() throws Exception {
        when(storageClient.getPresignedObjectUrl(any(GetPresignedObjectUrlArgs.class)))
                .thenReturn("https://storage.local/get");

        String url = storageService.presignGetUrl(OBJECT_KEY, Duration.ofHours(2));

        assertEquals("https://storage.local/get", url);
        ArgumentCaptor<GetPresignedObjectUrlArgs> captor = ArgumentCaptor.forClass(GetPresignedObjectUrlArgs.class);
        verify(storageClient).getPresignedObjectUrl(captor.capture());
        GetPresignedObjectUrlArgs args = captor.getValue();
        assertEquals(Http.Method.GET, args.method());
        assertEquals(BUCKET, args.bucket());
        assertEquals(OBJECT_KEY, args.object());
        assertEquals(7200, args.expiry());
    }

    @Test
    void shouldListAndSortAllPartsAcrossPages() {
        Part partTwo = part(2, "etag-2", 2048L);
        Part partOne = part(1, "etag-1", 1024L);
        ListPartsResponse firstResponse = new ListPartsResponse(null, null, null, null,
                listPartsResult(true, 2, Arrays.asList(partTwo, partOne)));
        Part partThree = part(3, "etag-3", 512L);
        ListPartsResponse secondResponse = new ListPartsResponse(null, null, null, null,
                listPartsResult(false, null, Collections.singletonList(partThree)));
        when(storageClient.listParts(any(ListPartsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(firstResponse))
                .thenReturn(CompletableFuture.completedFuture(secondResponse));

        List<StoragePart> parts = storageService.listParts(OBJECT_KEY, "upload-1");

        assertEquals(3, parts.size());
        assertEquals(1, parts.get(0).getPartNumber());
        assertEquals("etag-1", parts.get(0).getEtag());
        assertEquals(1024L, parts.get(0).getSize());
        assertEquals(2, parts.get(1).getPartNumber());
        assertEquals(3, parts.get(2).getPartNumber());
        assertEquals("etag-3", parts.get(2).getEtag());
        ArgumentCaptor<ListPartsArgs> captor = ArgumentCaptor.forClass(ListPartsArgs.class);
        verify(storageClient, org.mockito.Mockito.times(2)).listParts(captor.capture());
        List<ListPartsArgs> allArgs = captor.getAllValues();
        assertEquals(BUCKET, allArgs.get(0).bucket());
        assertEquals(OBJECT_KEY, allArgs.get(0).object());
        assertEquals("upload-1", allArgs.get(0).uploadId());
        assertNull(allArgs.get(0).partNumberMarker());
        assertEquals(Integer.valueOf(2), allArgs.get(1).partNumberMarker());
    }

    @Test
    void shouldCompleteMultipartUploadWithPartsSortedByPartNumber() {
        when(storageClient.completeMultipartUpload(any(CompleteMultipartUploadArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(mock(ObjectWriteResponse.class)));
        List<StoragePart> parts = new ArrayList<>();
        parts.add(new StoragePart(2, "etag-2", 2048L));
        parts.add(new StoragePart(1, "etag-1", 1024L));

        storageService.completeMultipartUpload(OBJECT_KEY, "upload-1", parts);

        ArgumentCaptor<CompleteMultipartUploadArgs> captor =
                ArgumentCaptor.forClass(CompleteMultipartUploadArgs.class);
        verify(storageClient).completeMultipartUpload(captor.capture());
        CompleteMultipartUploadArgs args = captor.getValue();
        assertEquals(BUCKET, args.bucket());
        assertEquals(OBJECT_KEY, args.object());
        assertEquals("upload-1", args.uploadId());
        assertEquals(2, args.parts().length);
        assertEquals(1, args.parts()[0].partNumber());
        assertEquals("etag-1", args.parts()[0].etag());
        assertEquals(2, args.parts()[1].partNumber());
        assertEquals("etag-2", args.parts()[1].etag());
    }

    @Test
    void shouldAbortMultipartUpload() {
        when(storageClient.abortMultipartUpload(any(AbortMultipartUploadArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        storageService.abortMultipartUpload(OBJECT_KEY, "upload-1");

        ArgumentCaptor<AbortMultipartUploadArgs> captor = ArgumentCaptor.forClass(AbortMultipartUploadArgs.class);
        verify(storageClient).abortMultipartUpload(captor.capture());
        assertEquals(BUCKET, captor.getValue().bucket());
        assertEquals(OBJECT_KEY, captor.getValue().object());
        assertEquals("upload-1", captor.getValue().uploadId());
    }

    @Test
    void shouldReadLimitedObjectPrefixWithRangeAndCloseStream() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        ByteArrayInputStream delegate = new ByteArrayInputStream("0123456789".getBytes(StandardCharsets.UTF_8));
        when(response.read(any(byte[].class), anyInt(), anyInt())).thenAnswer(invocation -> {
            byte[] buffer = invocation.getArgument(0);
            int offset = invocation.getArgument(1);
            int length = invocation.getArgument(2);
            return delegate.read(buffer, offset, length);
        });
        when(storageClient.getObject(any(GetObjectArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(response));

        byte[] prefix = storageService.readObjectPrefix(OBJECT_KEY, 4);

        assertArrayEquals("0123".getBytes(StandardCharsets.UTF_8), prefix);
        ArgumentCaptor<GetObjectArgs> captor = ArgumentCaptor.forClass(GetObjectArgs.class);
        verify(storageClient).getObject(captor.capture());
        assertEquals(BUCKET, captor.getValue().bucket());
        assertEquals(OBJECT_KEY, captor.getValue().object());
        assertEquals(Long.valueOf(0L), captor.getValue().offset());
        assertEquals(Long.valueOf(4L), captor.getValue().length());
        verify(response).close();
    }

    @Test
    void shouldTranslateIoExceptionWhenReadingObjectPrefix() throws Exception {
        GetObjectResponse response = mock(GetObjectResponse.class);
        when(response.read(any(byte[].class), anyInt(), anyInt())).thenThrow(new IOException("read failed"));
        when(storageClient.getObject(any(GetObjectArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(response));

        StorageException ex = assertThrows(StorageException.class,
                () -> storageService.readObjectPrefix(OBJECT_KEY, 16));

        assertTrue(ex.getMessage().contains("读取对象前缀失败"));
        verify(response).close();
    }

    @Test
    void shouldTranslateStorageFutureFailureWhenReadingObjectPrefix() {
        when(storageClient.getObject(any(GetObjectArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("get failed")));

        StorageException ex = assertThrows(StorageException.class,
                () -> storageService.readObjectPrefix(OBJECT_KEY, 16));

        assertTrue(ex.getMessage().contains("get failed"));
    }

    @Test
    void shouldRejectNonPositivePrefixLength() {
        assertThrows(IllegalArgumentException.class, () -> storageService.readObjectPrefix(OBJECT_KEY, 0));

        verifyNoInteractions(storageClient);
    }

    @Test
    void shouldReturnSizeAndEtagWhenStatObject() {
        StatObjectResponse response = mock(StatObjectResponse.class);
        when(response.size()).thenReturn(1048576L);
        when(response.etag()).thenReturn("etag-object");
        when(storageClient.statObject(any(StatObjectArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(response));

        StorageObjectInfo info = storageService.statObject(OBJECT_KEY);

        assertEquals(1048576L, info.getSize());
        assertEquals("etag-object", info.getEtag());
        ArgumentCaptor<StatObjectArgs> captor = ArgumentCaptor.forClass(StatObjectArgs.class);
        verify(storageClient).statObject(captor.capture());
        assertEquals(BUCKET, captor.getValue().bucket());
        assertEquals(OBJECT_KEY, captor.getValue().object());
    }

    @Test
    void shouldRemoveObject() {
        when(storageClient.removeObject(any(RemoveObjectArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        storageService.removeObject(OBJECT_KEY);

        ArgumentCaptor<RemoveObjectArgs> captor = ArgumentCaptor.forClass(RemoveObjectArgs.class);
        verify(storageClient).removeObject(captor.capture());
        assertEquals(BUCKET, captor.getValue().bucket());
        assertEquals(OBJECT_KEY, captor.getValue().object());
    }

    @Test
    void shouldExposeS3ErrorCodeWhenOperationFails() {
        ErrorResponseException cause = mock(ErrorResponseException.class);
        when(cause.errorResponse()).thenReturn(
                new ErrorResponse("NoSuchUpload", "upload not found", null, null, null, null, null));
        when(storageClient.abortMultipartUpload(any(AbortMultipartUploadArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(cause));

        StorageException ex = assertThrows(StorageException.class,
                () -> storageService.abortMultipartUpload(OBJECT_KEY, "upload-1"));

        assertEquals("NoSuchUpload", ex.getErrorCode());
        assertTrue(ex.isErrorCode("NoSuchUpload"));
    }

    private Part part(int partNumber, String etag, long size) {
        Part part = mock(Part.class);
        when(part.partNumber()).thenReturn(partNumber);
        when(part.etag()).thenReturn(etag);
        when(part.partSize()).thenReturn(size);
        return part;
    }

    private ListPartsResult listPartsResult(boolean truncated, Integer nextMarker, List<Part> parts) {
        ListPartsResult result = mock(ListPartsResult.class);
        when(result.isTruncated()).thenReturn(truncated);
        if (nextMarker != null) {
            when(result.nextPartNumberMarker()).thenReturn(nextMarker);
        }
        when(result.parts()).thenReturn(parts);
        return result;
    }
}
