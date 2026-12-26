package com.chenyie7.fox.framework.storage;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    private MinioAsyncClient storageClient;

    private StorageProperties properties;

    private StorageBucketInitializer initializer;

    @BeforeEach
    void setUp() {
        properties = new StorageProperties();
        properties.setBucket("test-bucket");
        properties.setInitializeBucket(true);
        initializer = new StorageBucketInitializer(storageClient, properties);
    }

    @Test
    void shouldCreateBucketAndApplyLifecycleAndCorsWhenBucketMissing() {
        stubBucketMissing();
        stubLifecycleAndCors();

        initializer.run(null);

        ArgumentCaptor<MakeBucketArgs> makeBucketCaptor = ArgumentCaptor.forClass(MakeBucketArgs.class);
        verify(storageClient).makeBucket(makeBucketCaptor.capture());
        assertEquals("test-bucket", makeBucketCaptor.getValue().bucket());
        assertEquals("", makeBucketCaptor.getValue().region());
        ArgumentCaptor<SetBucketLifecycleArgs> lifecycleCaptor =
                ArgumentCaptor.forClass(SetBucketLifecycleArgs.class);
        verify(storageClient).setBucketLifecycle(lifecycleCaptor.capture());
        SetBucketLifecycleArgs lifecycleArgs = lifecycleCaptor.getValue();
        assertEquals("test-bucket", lifecycleArgs.bucket());
        List<LifecycleConfiguration.Rule> rules = lifecycleArgs.config().rules();
        assertEquals(1, rules.size());
        LifecycleConfiguration.Rule rule = rules.get(0);
        assertEquals(Status.ENABLED, rule.status());
        assertEquals(1, rule.abortIncompleteMultipartUpload().daysAfterInitiation());
        assertEquals("", rule.filter().prefix());
        ArgumentCaptor<SetBucketCorsArgs> corsCaptor = ArgumentCaptor.forClass(SetBucketCorsArgs.class);
        verify(storageClient).setBucketCors(corsCaptor.capture());
        CORSConfiguration.CORSRule corsRule = corsCaptor.getValue().config().rules().get(0);
        assertTrue(corsRule.allowedMethods().containsAll(Arrays.asList("GET", "PUT", "HEAD")));
        assertTrue(corsRule.exposeHeaders().contains("ETag"));
        assertTrue(corsRule.allowedOrigins().contains("*"));
    }

    @Test
    void shouldCreateBucketWithConfiguredRegionWhenRegionIsNotUsEastOne() {
        properties.setRegion("cn-east-1");
        stubBucketMissing();
        stubLifecycleAndCors();

        initializer.run(null);

        ArgumentCaptor<MakeBucketArgs> captor = ArgumentCaptor.forClass(MakeBucketArgs.class);
        verify(storageClient).makeBucket(captor.capture());
        assertEquals("cn-east-1", captor.getValue().region());
    }

    @Test
    void shouldCreateBucketWithEmptyLocationConstraintWhenRegionIsUsEastOne() {
        properties.setRegion("us-east-1");
        stubBucketMissing();
        stubLifecycleAndCors();

        initializer.run(null);

        ArgumentCaptor<MakeBucketArgs> captor = ArgumentCaptor.forClass(MakeBucketArgs.class);
        verify(storageClient).makeBucket(captor.capture());
        assertEquals("", captor.getValue().region());
    }

    @Test
    void shouldSkipBucketCreationWhenBucketExists() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        stubLifecycleAndCors();

        initializer.run(null);

        verify(storageClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(storageClient).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(storageClient).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldOnlyCheckBucketAccessWhenAutoInitializeDisabled() {
        properties.setInitializeBucket(false);
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));

        initializer.run(null);

        verify(storageClient).bucketExists(any(BucketExistsArgs.class));
        verify(storageClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(storageClient, never()).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(storageClient, never()).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldFailFastWhenBucketNameBlank() {
        properties.setBucket("  ");

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> initializer.run(null));

        assertTrue(ex.getMessage().contains("fox.storage.bucket"));
        verifyNoInteractions(storageClient);
    }

    @Test
    void shouldOnlyCheckBucketAccessWhenInitializeBucketNotEnabled() {
        properties.setInitializeBucket(null);
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));

        initializer.run(null);

        verify(storageClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(storageClient, never()).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(storageClient, never()).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldFailFastWhenAutoInitializeDisabledAndBucketMissing() {
        properties.setInitializeBucket(false);
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(false));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> initializer.run(null));

        assertTrue(ex.getMessage().contains("test-bucket"));
        verify(storageClient, never()).makeBucket(any(MakeBucketArgs.class));
        verify(storageClient, never()).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(storageClient, never()).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldFailFastWhenBucketExistenceCheckFails() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("connect refused")));

        assertThrows(StorageException.class, () -> initializer.run(null));

        verify(storageClient, never()).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void shouldFailFastWhenBucketCreationFails() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(false));
        when(storageClient.makeBucket(any(MakeBucketArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("create failed")));

        assertThrows(StorageException.class, () -> initializer.run(null));

        verify(storageClient, never()).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
        verify(storageClient, never()).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldStillApplyCorsWhenLifecycleRuleRejected() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(storageClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("unsupported lifecycle")));
        when(storageClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));

        assertDoesNotThrow(() -> initializer.run(null));

        verify(storageClient).setBucketCors(any(SetBucketCorsArgs.class));
    }

    @Test
    void shouldStillApplyLifecycleWhenCorsRejected() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(true));
        when(storageClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(storageClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("unsupported cors")));

        assertDoesNotThrow(() -> initializer.run(null));

        verify(storageClient).setBucketLifecycle(any(SetBucketLifecycleArgs.class));
    }

    private void stubBucketMissing() {
        when(storageClient.bucketExists(any(BucketExistsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(false));
        when(storageClient.makeBucket(any(MakeBucketArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(mock(GenericResponse.class)));
    }

    private void stubLifecycleAndCors() {
        when(storageClient.setBucketLifecycle(any(SetBucketLifecycleArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(storageClient.setBucketCors(any(SetBucketCorsArgs.class)))
                .thenReturn(CompletableFuture.completedFuture(null));
    }
}
