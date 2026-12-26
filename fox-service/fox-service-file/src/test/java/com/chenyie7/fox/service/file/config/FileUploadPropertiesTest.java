package com.chenyie7.fox.service.file.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.util.unit.DataSize;

/**
 * {@link FileUploadProperties} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
class FileUploadPropertiesTest {

    @Test
    void shouldProvideDefaultScenePoliciesAndLimits() {
        FileUploadProperties properties = new FileUploadProperties();

        assertEquals(Duration.ofHours(24), properties.getTaskExpire());
        assertEquals(Duration.ofMinutes(15), properties.getSignExpire());
        assertEquals(Duration.ofHours(2), properties.getAccessUrlExpire());
        assertEquals(DataSize.ofMegabytes(5), properties.getMinPartSize());
        assertEquals(DataSize.ofGigabytes(5), properties.getMaxPartSize());
        assertEquals(Integer.valueOf(1000), properties.getTargetPartCount());
        assertEquals(Integer.valueOf(1000), properties.getMaxPartsPerRequest());

        FileUploadProperties.ScenePolicy video = properties.getScenes().get("VIDEO_SOURCE");
        assertEquals(DataSize.ofGigabytes(50), video.getMaxSize());
        assertEquals(Arrays.asList("mp4", "mov", "webm"), video.getExtensions());

        FileUploadProperties.ScenePolicy cover = properties.getScenes().get("VIDEO_COVER");
        assertEquals(DataSize.ofMegabytes(5), cover.getMaxSize());
        assertEquals(Arrays.asList("jpg", "jpeg", "png", "webp"), cover.getExtensions());

        FileUploadProperties.ScenePolicy avatar = properties.getScenes().get("AVATAR");
        assertEquals(DataSize.ofMegabytes(5), avatar.getMaxSize());
        assertEquals(Arrays.asList("jpg", "jpeg", "png", "webp"), avatar.getExtensions());

        assertEquals(Arrays.asList("video/mp4"), properties.getExtensionContentTypes().get("mp4"));
        assertEquals(Arrays.asList("video/quicktime"), properties.getExtensionContentTypes().get("mov"));
        assertEquals(Arrays.asList("video/webm"), properties.getExtensionContentTypes().get("webm"));
        assertEquals(Arrays.asList("image/jpeg"), properties.getExtensionContentTypes().get("jpg"));
        assertEquals(Arrays.asList("image/jpeg"), properties.getExtensionContentTypes().get("jpeg"));
        assertEquals(Arrays.asList("image/png"), properties.getExtensionContentTypes().get("png"));
        assertEquals(Arrays.asList("image/webp"), properties.getExtensionContentTypes().get("webp"));
    }

    @Test
    void shouldAllowCustomizingScenePolicy() {
        FileUploadProperties properties = new FileUploadProperties();
        FileUploadProperties.ScenePolicy custom = new FileUploadProperties.ScenePolicy();
        custom.setMaxSize(DataSize.ofMegabytes(1));
        custom.setExtensions(List.of("txt"));
        properties.getScenes().put("CUSTOM", custom);
        properties.getExtensionContentTypes().put("txt", List.of("text/plain"));

        assertTrue(properties.getScenes().containsKey("CUSTOM"));
        assertEquals(DataSize.ofMegabytes(1), properties.getScenes().get("CUSTOM").getMaxSize());
        assertFalse(properties.getScenes().isEmpty());
    }

    @Test
    void shouldBindConfiguredScenesAndPartLimitsFromProperties() {
        new ApplicationContextRunner()
                .withUserConfiguration(PropertiesTestConfig.class)
                .withPropertyValues(
                        "fox.file.upload.task-expire=12h",
                        "fox.file.upload.min-part-size=6MB",
                        "fox.file.upload.target-part-count=500",
                        "fox.file.upload.max-parts-per-request=200",
                        "fox.file.upload.scenes.video_source.max-size=20GB",
                        "fox.file.upload.scenes.video_source.extensions[0]=mp4",
                        "fox.file.upload.extension-content-types.mp4[0]=video/mp4")
                .run(context -> {
                    FileUploadProperties bound = context.getBean(FileUploadProperties.class);
                    assertEquals(Duration.ofHours(12), bound.getTaskExpire());
                    assertEquals(DataSize.ofMegabytes(6), bound.getMinPartSize());
                    assertEquals(Integer.valueOf(500), bound.getTargetPartCount());
                    assertEquals(Integer.valueOf(200), bound.getMaxPartsPerRequest());
                    FileUploadProperties.ScenePolicy policy = bound.getScenes().get("video_source");
                    assertEquals(DataSize.ofGigabytes(20), policy.getMaxSize());
                    assertEquals(List.of("mp4"), policy.getExtensions());
                    assertEquals(List.of("video/mp4"), bound.getExtensionContentTypes().get("mp4"));
                });
    }

    /**
     * 测试用属性绑定配置。
     *
     * @author chenyie7
     * @date 2026/12/25
     */
    @EnableConfigurationProperties(FileUploadProperties.class)
    static class PropertiesTestConfig {
    }
}
