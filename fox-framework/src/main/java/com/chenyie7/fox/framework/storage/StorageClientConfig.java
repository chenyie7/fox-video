package com.chenyie7.fox.framework.storage;

import io.minio.MinioAsyncClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * 对象存储（S3 兼容协议）客户端配置。
 * 使用 io.minio 客户端作为通用 S3 协议客户端，可对接 RustFS 等 S3 兼容对象存储服务。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Configuration
@EnableConfigurationProperties(StorageProperties.class)
@ConditionalOnProperty(prefix = "fox.storage", name = "enabled", havingValue = "true", matchIfMissing = false)
public class StorageClientConfig {

    /**
     * 创建对象存储异步客户端，并设置连接、写入、读取超时时间。
     */
    @Bean
    public MinioAsyncClient storageClient(StorageProperties properties) {
        if (!StringUtils.hasText(properties.getEndpoint())
                || !StringUtils.hasText(properties.getAccessKey())
                || !StringUtils.hasText(properties.getSecretKey())) {
            throw new IllegalStateException("fox.storage.endpoint、access-key、secret-key 必须配置");
        }
        MinioAsyncClient.Builder builder = MinioAsyncClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey());
        // us-east-1 为 SDK 默认区域；建桶时为兼容 RustFS 需传入空 region，因此此处不显式设置
        if (StringUtils.hasText(properties.getRegion())
                && !StorageClientSupport.US_EAST_1_REGION.equals(properties.getRegion())) {
            builder.region(properties.getRegion());
        }
        MinioAsyncClient client = builder.build();
        client.setTimeout(properties.getConnectTimeout().toMillis(),
                properties.getWriteTimeout().toMillis(),
                properties.getReadTimeout().toMillis());
        return client;
    }
}
