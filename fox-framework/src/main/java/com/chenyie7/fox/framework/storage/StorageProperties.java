package com.chenyie7.fox.framework.storage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 对象存储配置。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@Setter
@ToString(exclude = {"accessKey", "secretKey"})
@ConfigurationProperties(prefix = "fox.storage")
public class StorageProperties {

    /**
     * 是否启用对象存储组件（默认关闭，需显式配置为 true）
     */
    private Boolean enabled = false;

    /**
     * 对象存储服务地址（如 RustFS 等 S3 兼容服务）
     */
    private String endpoint;

    /**
     * Access Key
     */
    private String accessKey;

    /**
     * Secret Key
     */
    private String secretKey;

    /**
     * 存储桶名称
     */
    private String bucket = "fox-video";

    /**
     * 区域，未配置时由客户端自动获取
     */
    private String region;

    /**
     * 连接超时时间
     */
    private Duration connectTimeout = Duration.ofSeconds(10);

    /**
     * 写入超时时间
     */
    private Duration writeTimeout = Duration.ofSeconds(30);

    /**
     * 读取超时时间
     */
    private Duration readTimeout = Duration.ofSeconds(60);

    /**
     * 启动时是否自动初始化存储桶（创建桶、设置生命周期与 CORS）。
     * 默认关闭，仅显式开启时执行；未开启时仍会校验桶可访问，生产环境由运维预先配置。
     */
    private Boolean initializeBucket = false;

    /**
     * 未完成分片上传的自动中止天数
     */
    private Integer abortIncompleteMultipartUploadDays = 1;

    /**
     * CORS 允许的来源
     */
    private List<String> corsAllowedOrigins = new ArrayList<>(Collections.singletonList("*"));

    /**
     * CORS 允许的请求头
     */
    private List<String> corsAllowedHeaders = new ArrayList<>(Collections.singletonList("*"));

    /**
     * CORS 允许的方法
     */
    private List<String> corsAllowedMethods = new ArrayList<>(Arrays.asList("GET", "PUT", "HEAD"));

    /**
     * CORS 暴露的响应头，浏览器需要读取 ETag 用于合并
     */
    private List<String> corsExposeHeaders = new ArrayList<>(Collections.singletonList("ETag"));

    /**
     * CORS 预检缓存时间（秒）
     */
    private Integer corsMaxAgeSeconds = 3600;
}
