package com.chenyie7.fox.service.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 取消上传请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class AbortUploadRequest {

    /**
     * 上传任务业务编号（由初始化接口返回，非数据库主键）
     */
    @NotBlank(message = "文件编号不能为空")
    @Size(max = 32, message = "文件编号长度不能超过 32 位")
    private String fileNo;
}
