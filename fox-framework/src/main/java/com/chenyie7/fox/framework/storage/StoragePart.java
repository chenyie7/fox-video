package com.chenyie7.fox.framework.storage;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 已上传分片信息。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@AllArgsConstructor
public class StoragePart {

    /**
     * 分片号，从 1 开始
     */
    private final Integer partNumber;

    /**
     * 分片 ETag（不含引号）
     */
    private final String etag;

    /**
     * 分片大小（字节）
     */
    private final Long size;
}
