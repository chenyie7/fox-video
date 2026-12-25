package com.chenyie7.fox.service.file.vo;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 单个分片的上传地址。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class SignedPartVO {

    /**
     * 分片号
     */
    private Integer partNumber;

    /**
     * PUT 预签名地址
     */
    private String uploadUrl;
}
