package com.chenyie7.fox.framework.storage;

import io.minio.MinioAsyncClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * MinIO 客户端配置。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Configuration
@EnableConfigurationProperties(StorageProperties.class)
@ConditionalOnProperty(prefix = "fox.storage", name = "enabled", havingValue = "true", matchIfMissing = false)
public class MinioConfig {

    /**
     * 创建 MinIO 异步客户端，并设置连接、写入、读取超时时间。
     */
    @Bean
    public MinioAsyncClient minioAsyncClient(StorageProperties properties) {
        if (!StringUtils.hasText(properties.getEndpoint())
                || !StringUtils.hasText(properties.getAccessKey())
                || !StringUtils.hasText(properties.getSecretKey())) {
            throw new IllegalStateException("fox.storage.endpoint、access-key、secret-key 必须配置");
        }
        MinioAsyncClient.Builder builder = MinioAsyncClient.builder()
                .endpoint(properties.getEndpoint())
                .credentials(properties.getAccessKey(), properties.getSecretKey());
        if (StringUtils.hasText(properties.getRegion())) {
            builder.region(properties.getRegion());
        }
        MinioAsyncClient client = builder.build();
        client.setTimeout(properties.getConnectTimeout().toMillis(),
                properties.getWriteTimeout().toMillis(),
                properties.getReadTimeout().toMillis());
        return client;
    }
}
