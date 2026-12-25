package com.chenyie7.fox.service.file.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 文件上传任务。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Getter
@ToString(callSuper = true)
@Setter
@TableName("fox_file")
public class FileUploadTask extends BaseEntity {

    /**
     * 对外业务编号（非主键），用于用户端接口与对象存储路径
     */
    private String fileNo;

    /**
     * 上传用户 ID
     */
    private Long userId;

    /**
     * 上传场景
     */
    private String scene;

    /**
     * 原始文件名（仅作记录）
     */
    private String fileName;

    /**
     * 文件类型
     */
    private String contentType;

    /**
     * 声明文件大小（字节）
     */
    private Long fileSize;

    /**
     * 后端生成的存储路径：{scene}/{yyyy}/{MM}/{fileNo}.{ext}
     */
    private String storagePath;

    /**
     * MinIO 分片上传会话 ID
     */
    private String uploadId;

    /**
     * 分片大小（字节）
     */
    private Long partSize;

    /**
     * 分片数量
     */
    private Integer partCount;

    /**
     * 状态：1 上传中，2 已完成，3 已取消，4 失败
     */
    private Integer status;

    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 乐观锁版本号
     */
    @Version
    private Integer version = 0;
}
