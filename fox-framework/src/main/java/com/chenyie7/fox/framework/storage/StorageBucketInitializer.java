package com.chenyie7.fox.framework.storage;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioAsyncClient;
import io.minio.SetBucketCorsArgs;
import io.minio.SetBucketLifecycleArgs;
import io.minio.messages.CORSConfiguration;
import io.minio.messages.Filter;
import io.minio.messages.LifecycleConfiguration;
import io.minio.messages.Status;
import java.util.Collections;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 启动时初始化 MinIO 存储桶：确保桶存在，并配置未完成分片自动中止的
 * 生命周期规则与浏览器直传 CORS。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "fox.storage", name = "enabled", havingValue = "true", matchIfMissing = true)
public class StorageBucketInitializer implements ApplicationRunner {

    private static final String LIFECYCLE_RULE_ID = "fox-abort-incomplete-multipart-upload";

    private static final String CORS_RULE_ID = "fox-file-upload";

    private final MinioAsyncClient minioClient;

    private final StorageProperties properties;

    /**
     * 启动时初始化存储桶，初始化失败只记录告警，不阻断应用启动。
     */
    @Override
    public void run(ApplicationArguments args) {
        if (Boolean.FALSE.equals(properties.getInitializeBucket())) {
            return;
        }
        try {
            initializeBucket();
        } catch (RuntimeException e) {
            log.warn("MinIO 存储桶初始化失败，请检查对象存储配置", e);
        }
    }

    private void initializeBucket() {
        String bucket = properties.getBucket();
        Boolean exists = MinioSupport.await(minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucket).build()));
        boolean missing = Boolean.FALSE.equals(exists) || exists == null;
        if (missing) {
            MinioSupport.await(minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(bucket).build()));
        }
        try {
            applyLifecycle(bucket);
        } catch (RuntimeException e) {
            // MinIO 服务端不实现该桶生命周期 API，改用 MINIO_API_STALE_UPLOADS_EXPIRY
            // （默认 24h）自动清理未完成分片；AWS S3 等支持该 API 的对象存储可自动生效。
            log.warn("配置存储桶 AbortIncompleteMultipartUpload 生命周期规则失败，"
                    + "MinIO 将通过环境变量 MINIO_API_STALE_UPLOADS_EXPIRY 自动清理未完成分片", e);
        }
        try {
            applyCors(bucket);
        } catch (RuntimeException e) {
            // MinIO 内置 CORS 默认允许 PUT/GET/HEAD 并暴露 ETag，
            // 可通过 MINIO_API_CORS_ALLOW_ORIGIN 配置来源。
            log.warn("配置存储桶 CORS 失败，MinIO 内置 CORS 默认已覆盖浏览器直传需求"
                    + "（MINIO_API_CORS_ALLOW_ORIGIN）", e);
        }
    }

    private void applyLifecycle(String bucket) {
        LifecycleConfiguration.Rule rule = new LifecycleConfiguration.Rule(
                Status.ENABLED,
                new LifecycleConfiguration.AbortIncompleteMultipartUpload(
                        properties.getAbortIncompleteMultipartUploadDays()),
                null,
                new Filter(""),
                LIFECYCLE_RULE_ID,
                null,
                null,
                null);
        LifecycleConfiguration configuration =
                new LifecycleConfiguration(Collections.singletonList(rule));
        MinioSupport.await(minioClient.setBucketLifecycle(SetBucketLifecycleArgs.builder()
                .bucket(bucket)
                .config(configuration)
                .build()));
    }

    private void applyCors(String bucket) {
        CORSConfiguration.CORSRule rule = new CORSConfiguration.CORSRule(
                properties.getCorsAllowedHeaders(),
                properties.getCorsAllowedMethods(),
                properties.getCorsAllowedOrigins(),
                properties.getCorsExposeHeaders(),
                CORS_RULE_ID,
                properties.getCorsMaxAgeSeconds());
        CORSConfiguration configuration = new CORSConfiguration(Collections.singletonList(rule));
        MinioSupport.await(minioClient.setBucketCors(SetBucketCorsArgs.builder()
                .bucket(bucket)
                .config(configuration)
                .build()));
    }
}
