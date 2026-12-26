package com.chenyie7.fox.service.file.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 获取分片上传地址请求。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class SignPartsRequest {

    /**
     * 上传任务业务编号（由初始化接口返回，非数据库主键）
     */
    @NotBlank(message = "文件编号不能为空")
    @Size(max = 32, message = "文件编号长度不能超过 32 位")
    private String fileNo;

    /**
     * 分片号列表，单次最多 1000 个
     */
    @NotEmpty(message = "分片号列表不能为空")
    @Size(max = 1000, message = "分片号数量不能超过 1000 个")
    private List<@NotNull(message = "分片号不能为空") Integer> partNumbers;
}
