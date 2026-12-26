package com.chenyie7.fox.service.file.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 已上传分片信息。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class UploadedPartVO {

    /**
     * 分片号
     */
    private Integer partNumber;

    /**
     * 分片 ETag
     */
    private String etag;

    /**
     * 分片大小（字节，使用基本类型保证 JSON 序列化为数字）
     */
    private long size;
}
