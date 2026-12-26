package com.chenyie7.fox.framework.storage;

import static org.assertj.core.api.Assertions.assertThat;

import io.minio.MinioAsyncClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * 对象存储组件按开关装配的上下文测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
class StorageConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(StorageTestConfig.class);

    @Test
    void shouldNotCreateStorageBeansWhenDisabled() {
        contextRunner.withPropertyValues("fox.storage.enabled=false").run(context -> {
            assertThat(context).doesNotHaveBean(MinioAsyncClient.class);
            assertThat(context).doesNotHaveBean(StorageService.class);
            assertThat(context).doesNotHaveBean(StorageBucketInitializer.class);
        });
    }

    @Test
    void shouldCreateStorageBeansWhenEnabledAndCredentialsConfigured() {
        contextRunner.withPropertyValues(
                        "fox.storage.enabled=true",
                        "fox.storage.endpoint=http://localhost:9000",
                        "fox.storage.access-key=test-access-key",
                        "fox.storage.secret-key=test-secret-key")
                .run(context -> {
                    assertThat(context).hasSingleBean(MinioAsyncClient.class);
                    assertThat(context).hasBean("storageClient");
                    assertThat(context).hasSingleBean(StorageService.class);
                    assertThat(context).hasSingleBean(StorageBucketInitializer.class);
                });
    }

    @Test
    void shouldNotCreateStorageBeansWhenEnabledMissing() {
        contextRunner.withPropertyValues(
                        "fox.storage.endpoint=http://localhost:9000",
                        "fox.storage.access-key=test-access-key",
                        "fox.storage.secret-key=test-secret-key")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(MinioAsyncClient.class);
                    assertThat(context).doesNotHaveBean(StorageService.class);
                    assertThat(context).doesNotHaveBean(StorageBucketInitializer.class);
                });
    }

    @Test
    void shouldDefaultStorageEnabledToFalse() {
        assertThat(new StorageProperties().getEnabled()).isFalse();
    }

    @Test
    void shouldDefaultInitializeBucketToFalse() {
        assertThat(new StorageProperties().getInitializeBucket()).isFalse();
    }

    @Test
    void shouldFailWhenEnabledAndCredentialsMissing() {
        contextRunner.withPropertyValues("fox.storage.enabled=true").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure()).hasRootCauseInstanceOf(IllegalStateException.class);
        });
    }

    /**
     * 测试用对象存储组件配置。
     *
     * @author chenyie7
     * @date 2026/12/25
     */
    @Configuration
    @Import({StorageClientConfig.class, StorageServiceImpl.class, StorageBucketInitializer.class})
    static class StorageTestConfig {
    }
}
