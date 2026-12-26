package com.chenyie7.fox.framework.storage;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.minio.MinioAsyncClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link StorageClientConfig} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/27
 */
class StorageClientConfigTest {

    private StorageClientConfig config;

    private StorageProperties properties;

    @BeforeEach
    void setUp() {
        config = new StorageClientConfig();
        properties = new StorageProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setAccessKey("test-access-key");
        properties.setSecretKey("test-secret-key");
    }

    @Test
    void shouldCreateStorageClientWhenRequiredPropertiesConfigured() {
        try (MinioAsyncClient client = config.storageClient(properties)) {
            assertNotNull(client);
        }
    }

    @Test
    void shouldFailWhenEndpointMissing() {
        properties.setEndpoint(" ");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> config.storageClient(properties));

        assertTrue(ex.getMessage().contains("endpoint"));
    }

    @Test
    void shouldFailWhenAccessKeyMissing() {
        properties.setAccessKey(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> config.storageClient(properties));

        assertTrue(ex.getMessage().contains("access-key"));
    }

    @Test
    void shouldFailWhenSecretKeyMissing() {
        properties.setSecretKey("");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> config.storageClient(properties));

        assertTrue(ex.getMessage().contains("secret-key"));
    }
}
