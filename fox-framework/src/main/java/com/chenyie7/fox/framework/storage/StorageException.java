package com.chenyie7.fox.framework.storage;

import lombok.Getter;

/**
 * 对象存储操作异常。保留 MinIO 错误码，便于业务层判断特定错误（如 NoSuchUpload）。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
public class StorageException extends RuntimeException {

    /**
     * MinIO / S3 错误码，非服务端错误时为空
     */
    private final String errorCode;

    public StorageException(String message, Throwable cause) {
        this(null, message, cause);
    }

    public StorageException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public boolean isErrorCode(String expectedCode) {
        return errorCode != null && errorCode.equals(expectedCode);
    }
}
