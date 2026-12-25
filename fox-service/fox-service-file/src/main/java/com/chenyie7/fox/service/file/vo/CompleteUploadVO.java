package com.chenyie7.fox.service.file.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合并完成结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class CompleteUploadVO {

    /**
     * 上传任务业务编号（非数据库主键）
     */
    private String fileNo;

    /**
     * 临时访问地址（GET 预签名，2 小时有效）
     */
    private String accessUrl;
}
