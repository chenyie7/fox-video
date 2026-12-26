package com.chenyie7.fox.framework.storage;

import io.minio.AbortMultipartUploadArgs;
import io.minio.CompleteMultipartUploadArgs;
import io.minio.CreateMultipartUploadArgs;
import io.minio.CreateMultipartUploadResponse;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.ListPartsArgs;
import io.minio.ListPartsResponse;
import io.minio.MinioAsyncClient;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.errors.MinioException;
import io.minio.messages.ListPartsResult;
import io.minio.messages.Part;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 对象存储服务实现：基于 MinIO 异步客户端完成分片上传相关操作。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "fox.storage", name = "enabled", havingValue = "true", matchIfMissing = true)
public class StorageServiceImpl implements StorageService {

    private static final int MAX_PARTS_PER_PAGE = 1000;

    private static final int INITIAL_PARTS_CAPACITY = 16;

    private static final String QUERY_PARAM_UPLOAD_ID = "uploadId";

    private static final String QUERY_PARAM_PART_NUMBER = "partNumber";

    private final MinioAsyncClient minioClient;

    private final StorageProperties properties;

    @Override
    public String createMultipartUpload(String objectKey, String contentType) {
        CreateMultipartUploadArgs args = CreateMultipartUploadArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .headers(new Http.Headers(Http.Headers.CONTENT_TYPE, contentType))
                .build();
        CreateMultipartUploadResponse response = MinioSupport.await(minioClient.createMultipartUpload(args));
        return response.result().uploadId();
    }

    @Override
    public String presignUploadPart(String objectKey, String uploadId, int partNumber, Duration expiry) {
        Map<String, String> queryParams = new HashMap<>(4);
        queryParams.put(QUERY_PARAM_UPLOAD_ID, uploadId);
        queryParams.put(QUERY_PARAM_PART_NUMBER, String.valueOf(partNumber));
        GetPresignedObjectUrlArgs args = GetPresignedObjectUrlArgs.builder()
                .method(Http.Method.PUT)
                .bucket(properties.getBucket())
                .object(objectKey)
                .expiry(toExpirySeconds(expiry))
                .extraQueryParams(queryParams)
                .build();
        try {
            return minioClient.getPresignedObjectUrl(args);
        } catch (MinioException e) {
            throw MinioSupport.translate(e);
        }
    }

    @Override
    public List<StoragePart> listParts(String objectKey, String uploadId) {
        List<StoragePart> parts = new ArrayList<>(INITIAL_PARTS_CAPACITY);
        Integer marker = null;
        while (true) {
            ListPartsArgs.Builder builder = ListPartsArgs.builder()
                    .bucket(properties.getBucket())
                    .object(objectKey)
                    .uploadId(uploadId)
                    .maxParts(MAX_PARTS_PER_PAGE);
            if (marker != null) {
                builder.partNumberMarker(marker);
            }
            ListPartsResponse response = MinioSupport.await(minioClient.listParts(builder.build()));
            ListPartsResult result = response.result();
            if (result != null && result.parts() != null) {
                for (Part part : result.parts()) {
                    parts.add(new StoragePart(part.partNumber(), part.etag(), part.partSize()));
                }
            }
            if (result == null || !result.isTruncated()) {
                break;
            }
            Integer nextMarker = result.nextPartNumberMarker();
            if (nextMarker == null || nextMarker.equals(marker)) {
                break;
            }
            marker = nextMarker;
        }
        parts.sort(Comparator.comparingInt(StoragePart::getPartNumber));
        return parts;
    }

    @Override
    public void completeMultipartUpload(String objectKey, String uploadId, List<StoragePart> parts) {
        List<StoragePart> sortedParts = new ArrayList<>(parts);
        sortedParts.sort(Comparator.comparingInt(StoragePart::getPartNumber));
        Part[] minioParts = new Part[sortedParts.size()];
        for (int i = 0; i < sortedParts.size(); i++) {
            StoragePart part = sortedParts.get(i);
            minioParts[i] = new Part(part.getPartNumber(), part.getEtag());
        }
        CompleteMultipartUploadArgs args = CompleteMultipartUploadArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .uploadId(uploadId)
                .parts(minioParts)
                .build();
        MinioSupport.await(minioClient.completeMultipartUpload(args));
    }

    @Override
    public void abortMultipartUpload(String objectKey, String uploadId) {
        AbortMultipartUploadArgs args = AbortMultipartUploadArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .uploadId(uploadId)
                .build();
        MinioSupport.await(minioClient.abortMultipartUpload(args));
    }

    @Override
    public String presignGetUrl(String objectKey, Duration expiry) {
        GetPresignedObjectUrlArgs args = GetPresignedObjectUrlArgs.builder()
                .method(Http.Method.GET)
                .bucket(properties.getBucket())
                .object(objectKey)
                .expiry(toExpirySeconds(expiry))
                .build();
        try {
            return minioClient.getPresignedObjectUrl(args);
        } catch (MinioException e) {
            throw MinioSupport.translate(e);
        }
    }

    @Override
    public StorageObjectInfo statObject(String objectKey) {
        StatObjectArgs args = StatObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .build();
        StatObjectResponse response = MinioSupport.await(minioClient.statObject(args));
        return new StorageObjectInfo(response.size(), response.etag());
    }

    @Override
    public void removeObject(String objectKey) {
        RemoveObjectArgs args = RemoveObjectArgs.builder()
                .bucket(properties.getBucket())
                .object(objectKey)
                .build();
        MinioSupport.await(minioClient.removeObject(args));
    }

    private int toExpirySeconds(Duration expiry) {
        long seconds = expiry.getSeconds();
        if (seconds <= 0) {
            throw new IllegalArgumentException("预签名有效期必须大于 0");
        }
        return (int) Math.min(seconds, Integer.MAX_VALUE);
    }
}
