package com.chenyie7.fox.service.file.api;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 已完成上传的文件信息，供其他模块校验并引用文件。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@Getter
@Setter
@ToString
public class CompletedFileVO {

    /**
     * 上传任务业务编号
     */
    private String fileNo;

    /**
     * 对象存储 key，不带前导 /
     */
    private String storagePath;

    /**
     * 文件 MIME 类型
     */
    private String contentType;

    /**
     * 文件大小（字节）
     */
    private long fileSize;
}
