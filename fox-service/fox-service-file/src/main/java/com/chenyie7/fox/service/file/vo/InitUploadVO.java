package com.chenyie7.fox.service.file.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 初始化分片上传结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class InitUploadVO {

    /**
     * 上传任务业务编号（非数据库主键）
     */
    private String fileNo;

    /**
     * 分片大小（字节，使用基本类型保证 JSON 序列化为数字）
     */
    private long partSize;

    /**
     * 分片数量
     */
    private Integer partCount;
}
