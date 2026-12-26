package com.chenyie7.fox.framework.storage;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;

/**
 * 已合并对象信息。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@AllArgsConstructor
public class StorageObjectInfo {

    /**
     * 对象大小（字节）
     */
    private final Long size;

    /**
     * 对象 ETag
     */
    private final String etag;
}
