package com.chenyie7.fox.framework.storage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.GenericResponse;
import io.minio.MinioAsyncClient;
import io.minio.SetBucketCorsArgs;
import io.minio.SetBucketLifecycleArgs;
import io.minio.messages.CORSConfiguration;
import io.minio.messages.LifecycleConfiguration;
import io.minio.messages.Status;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * {@link StorageBucketInitializer} 单元测试。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@ExtendWith(MockitoExtension.class)
class StorageBucketInitializerTest {

    @Mock
    private MinioAsyncClient minioClient;

    private StorageProperties properties;

    private StorageBucketInitializer initializer;

    @BeforeEach
    void setUp() {
        properties = new StorageProperties();
        properties.setBucket("test-bucket");
        initializer = new StorageBucketInitializer(minioClient, properties);
    }

    @Test
    void shouldCreateBucketAndApplyLifecycleAndCorsWhenBucketMissing() {
        stubBucketMissing();
        stubLifecycleAndCors();

        initializer.run(null);

        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
        ArgumentCaptor<SetBucketLifecycleArgs> lifecycleCaptor =
                ArgumentCaptor.forClass(SetBucketLifecycleArgs.class);
        verify(minioClient).setBucketLifecycle(lifecycleCaptor.capture());
        SetBucketLifecycleArgs lifecycleArgs = lifecycleCaptor.getValue();
        assertEquals("test-bucket", lifecycleArgs.bucket());
        List<LifecycleConfiguration.Rule> rules = lifecycleArgs.config().rules();
        assertEquals(1, rules.size());
        LifecycleConfiguration.Rule rule = rules.get(0);
        assertEquals(Status.ENABLED, rule.status());
        assertEquals(1, rule.abortIncompleteMultipartUpload().daysAfterInitiation());
        assertEquals("", rule.filter().prefix());
        ArgumentCaptor<SetBucketCorsArgs> corsCaptor = ArgumentCaptor.forClass(SetBucketCorsArgs.class);
        verify(minioClient).setBucketCors(corsCaptor.capture());
        CORSConfiguration.CORSRule corsRule = corsCaptor.getValue().config().rules().get(0);
        assertTrue(corsRule.allowedMethods().containsAll(Arrays.asList("GET", "PUT", "HEAD")));
        assertTrue(corsRule.exposeHeaders().contains("ETag"));
        assertTrue(corsRule.allowedOrigins().contains("*"));
    }

    @Test
    void shouldSkipBucketCreationWhenBucketExists() {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        stubLifecycleAndCors();

        initializer.run(null);

        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(minioClient).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(minioClient).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldSkipInitializationWhenDisabled() {
        properties.setInitializeBucket(false);

        initializer.run(null);

        verifyNoInteractions(minioClient);
    }

    @Test
    void shouldNotPropagateExceptionWhenBucketInitializationFails() {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("connect refused")));

        assertDoesNotThrow(() -> initializer.run(null));

        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void shouldStillApplyCorsWhenLifecycleRuleRejected() {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(minioClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("unsupported lifecycle")));
        when(minioClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertDoesNotThrow(() -> initializer.run(null));

        verify(minioClient).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldStillApplyLifecycleWhenCorsRejected() {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(minioClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(minioClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("unsupported cors")));

        assertDoesNotThrow(() -> initializer.run(null));

        verify(minioClient).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
    }

    private void stubBucketMissing() {
        when(minioClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(false));
        when(minioClient.makeBucket(any(MakeBucketArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(mock(GenericResponse.class)));
    }

    private void stubLifecycleAndCors() {
        when(minioClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(minioClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }
}
