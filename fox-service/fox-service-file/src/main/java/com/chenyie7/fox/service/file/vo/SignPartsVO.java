package com.chenyie7.fox.service.file.vo;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 获取分片上传地址结果。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString
@Setter
public class SignPartsVO {

    /**
     * 分片上传地址列表
     */
    private List<SignedPartVO> parts;

    /**
     * 地址有效期（秒，使用基本类型保证 JSON 序列化为数字）
     */
    private long expiresInSeconds;
}
