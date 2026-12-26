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
import org.springframework.util.StringUtils;

/**
 * 启动时校验对象存储桶可访问性；显式开启自动初始化时创建桶，并尝试配置未完成分片自动中止的
 * 生命周期规则与浏览器直传 CORS（对象存储调用失败时记录告警并继续启动）。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "fox.storage", name = "enabled", havingValue = "true", matchIfMissing = false)
public class StorageBucketInitializer implements ApplicationRunner {

    private static final String LIFECYCLE_RULE_ID = "fox-abort-incomplete-multipart-upload";

    private static final String CORS_RULE_ID = "fox-file-upload";

    private static final String EMPTY_REGION = "";

    private final MinioAsyncClient storageClient;

    private final StorageProperties properties;

    /**
     * 启动时校验存储桶可访问；仅当显式开启初始化时创建缺失的桶并尽力配置生命周期与 CORS。
     * 桶不可访问或无法创建时直接抛出异常阻断启动，避免配置错误延迟到首次上传才暴露。
     */
    @Override
    public void run(ApplicationArguments args) {
        String bucket = properties.getBucket();
        if (!StringUtils.hasText(bucket)) {
            throw new IllegalStateException("fox.storage.bucket 必须配置");
        }
        Boolean exists = StorageClientSupport.await(storageClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucket).build()));
        boolean bucketExists = Boolean.TRUE.equals(exists);
        if (!Boolean.TRUE.equals(properties.getInitializeBucket())) {
            if (!bucketExists) {
                throw new IllegalStateException("对象存储桶不存在或不可访问: " + bucket);
            }
            return;
        }
        if (!bucketExists) {
            createBucket(bucket);
        }
        try {
            applyLifecycle(bucket);
        } catch (StorageException e) {
            log.warn("配置存储桶 AbortIncompleteMultipartUpload 生命周期规则失败，未完成分片需由对象存储服务端策略或运维脚本清理", e);
        }
        try {
            applyCors(bucket);
        } catch (StorageException e) {
            log.warn("配置存储桶 CORS 失败，请确认对象存储服务端已配置浏览器直传所需的 CORS 规则", e);
        }
    }

    private void createBucket(String bucket) {
        MakeBucketArgs.Builder builder = MakeBucketArgs.builder().bucket(bucket);
        String region = properties.getRegion();
        if (!StringUtils.hasText(region) || StorageClientSupport.US_EAST_1_REGION.equals(region)) {
            // io.minio 客户端默认会发送 LocationConstraint=us-east-1，RustFS 1.1.0 会拒绝该值；
            // 传入空 region 后发送空的 LocationConstraint，RustFS 1.1.0 可正常建桶。
            builder.skipValidation(true).region(EMPTY_REGION);
        } else {
            builder.region(region);
        }
        StorageClientSupport.await(storageClient.makeBucket(builder.build()));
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
        StorageClientSupport.await(storageClient.setBucketLifecycle(SetBucketLifecycleArgs.builder()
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
        StorageClientSupport.await(storageClient.setBucketCors(SetBucketCorsArgs.builder()
                .bucket(bucket)
                .config(configuration)
                .build()));
    }
}
