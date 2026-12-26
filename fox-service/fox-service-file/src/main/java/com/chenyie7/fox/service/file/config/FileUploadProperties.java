package com.chenyie7.fox.service.file.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

/**
 * 文件上传配置：过期时间、分片规则、场景限制与扩展名对应的文件类型。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@Setter
@ToString
@ConfigurationProperties(prefix = "fox.file.upload")
public class FileUploadProperties {

    /**
     * 上传任务有效期
     */
    private Duration taskExpire = Duration.ofHours(24);

    /**
     * 分片上传地址有效期
     */
    private Duration signExpire = Duration.ofMinutes(15);

    /**
     * 完成后临时访问地址有效期
     */
    private Duration accessUrlExpire = Duration.ofHours(2);

    /**
     * 最小分片大小
     */
    private DataSize minPartSize = DataSize.ofMegabytes(5);

    /**
     * 最大分片大小
     */
    private DataSize maxPartSize = DataSize.ofGigabytes(5);

    /**
     * 计算分片大小时的参考分片数
     */
    private Integer targetPartCount = 1000;

    /**
     * 单次签名或合并请求允许提交的最大分片数
     */
    private Integer maxPartsPerRequest = 1000;

    /**
     * 场景策略：场景名 -> 扩展名与大小上限
     */
    private Map<String, ScenePolicy> scenes = defaultScenes();

    /**
     * 扩展名允许的 content type（小写扩展名 -> 允许的 MIME 类型列表），
     * 第一个非空值作为初始化上传与对象存储元数据使用的 canonical MIME。
     */
    private Map<String, List<String>> extensionContentTypes = defaultExtensionContentTypes();

    /**
     * 默认场景策略配置。
     */
    public static Map<String, ScenePolicy> defaultScenes() {
        Map<String, ScenePolicy> scenes = new LinkedHashMap<>(8);
        scenes.put("VIDEO_SOURCE", createScene(DataSize.ofGigabytes(50), "mp4", "mov", "webm"));
        scenes.put("VIDEO_COVER", createScene(DataSize.ofMegabytes(5), "jpg", "jpeg", "png", "webp"));
        scenes.put("AVATAR", createScene(DataSize.ofMegabytes(5), "jpg", "jpeg", "png", "webp"));
        return scenes;
    }

    /**
     * 默认扩展名与 contentType 映射。
     */
    public static Map<String, List<String>> defaultExtensionContentTypes() {
        Map<String, List<String>> types = new LinkedHashMap<>(16);
        types.put("mp4", Collections.singletonList("video/mp4"));
        types.put("mov", Collections.singletonList("video/quicktime"));
        types.put("webm", Collections.singletonList("video/webm"));
        types.put("jpg", Collections.singletonList("image/jpeg"));
        types.put("jpeg", Collections.singletonList("image/jpeg"));
        types.put("png", Collections.singletonList("image/png"));
        types.put("webp", Collections.singletonList("image/webp"));
        return types;
    }

    private static ScenePolicy createScene(DataSize maxSize, String... extensions) {
        ScenePolicy policy = new ScenePolicy();
        policy.setMaxSize(maxSize);
        policy.setExtensions(new ArrayList<>(Arrays.asList(extensions)));
        return policy;
    }

    /**
     * 单个上传场景的限制。
     *
     * @author chenyie7
     * @date 2026/12/25
     */
    @Getter
    @Setter
    @ToString
    public static class ScenePolicy {

        /**
         * 单文件大小上限
         */
        private DataSize maxSize;

        /**
         * 允许的扩展名（小写，不含点）
         */
        private List<String> extensions = new ArrayList<>(4);
    }
}
