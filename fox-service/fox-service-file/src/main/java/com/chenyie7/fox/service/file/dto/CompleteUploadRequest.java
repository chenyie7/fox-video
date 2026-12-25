package com.chenyie7.fox.service.file.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 合并分片请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class CompleteUploadRequest {

    /**
     * 上传任务业务编号（由初始化接口返回，非数据库主键）
     */
    @NotBlank(message = "文件编号不能为空")
    @Size(max = 32, message = "文件编号长度不能超过 32 位")
    private String fileNo;

    /**
     * 已上传分片信息列表，单次最多 1000 个
     */
    @NotEmpty(message = "分片列表不能为空")
    @Size(max = 1000, message = "分片数量不能超过 1000 个")
    @Valid
    private List<CompletePartRequest> parts;
}
