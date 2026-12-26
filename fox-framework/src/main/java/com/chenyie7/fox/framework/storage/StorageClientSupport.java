package com.chenyie7.fox.framework.storage;

import io.minio.errors.ErrorResponseException;
import io.minio.errors.MinioException;
import io.minio.messages.ErrorResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * 对象存储异步调用适配：阻塞等待结果并统一转换异常。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
final class StorageClientSupport {

    static final String US_EAST_1_REGION = "us-east-1";

    private StorageClientSupport() {
    }

    /**
     * 阻塞等待异步结果，并把执行异常转换为 {@link StorageException}。
     */
    static <T> T await(CompletableFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StorageException("对象存储操作被中断", e);
        } catch (ExecutionException e) {
            throw translate(e.getCause());
        }
    }

    /**
     * 将对象存储客户端 / OkHttp 异常转换为带错误码的 {@link StorageException}。
     */
    static StorageException translate(Throwable cause) {
        if (cause == null) {
            return new StorageException("对象存储操作失败: 未知错误", null);
        }
        Throwable current = cause;
        while (current instanceof CompletionException && current.getCause() != null) {
            current = current.getCause();
        }
        String errorCode = null;
        if (current instanceof ErrorResponseException) {
            ErrorResponse response = ((ErrorResponseException) current).errorResponse();
            if (response != null) {
                errorCode = response.code();
            }
        }
        String detail = current.getMessage() == null ? "未知错误" : current.getMessage();
        if (current instanceof MinioException) {
            return new StorageException(errorCode, "对象存储操作失败: " + detail, current);
        }
        detail = current.getClass().getSimpleName() + ": " + detail;
        return new StorageException(errorCode, "对象存储操作失败: " + detail, current);
    }
}
