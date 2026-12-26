package com.chenyie7.fox.framework.storage;

import java.time.Duration;
import java.util.List;

/**
 * 对象存储服务接口：分片上传、预签名地址、查询分片、合并、取消、对象信息与删除。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
public interface StorageService {

    /**
     * 创建分片上传会话。
     *
     * @param objectKey   对象存储路径
     * @param contentType 文件类型
     * @return 分片上传会话 ID
     * @throws StorageException 对象存储调用失败时抛出
     */
    String createMultipartUpload(String objectKey, String contentType);

    /**
     * 生成分片上传 PUT 预签名地址。
     *
     * @param objectKey  对象存储路径
     * @param uploadId   分片上传会话 ID
     * @param partNumber 分片号，从 1 开始
     * @param expiry     地址有效期
     * @return PUT 预签名地址
     * @throws StorageException 对象存储调用失败时抛出
     */
    String presignUploadPart(String objectKey, String uploadId, int partNumber, Duration expiry);

    /**
     * 查询已上传的分片，按分片号升序返回。
     *
     * @param objectKey 对象存储路径
     * @param uploadId  分片上传会话 ID
     * @return 已上传分片列表，无分片时返回空列表
     * @throws StorageException 对象存储调用失败时抛出
     */
    List<StoragePart> listParts(String objectKey, String uploadId);

    /**
     * 合并分片。
     *
     * @param objectKey 对象存储路径
     * @param uploadId  分片上传会话 ID
     * @param parts     待合并分片列表
     * @throws StorageException 对象存储调用失败时抛出
     */
    void completeMultipartUpload(String objectKey, String uploadId, List<StoragePart> parts);

    /**
     * 取消分片上传并清理已上传分片。
     *
     * @param objectKey 对象存储路径
     * @param uploadId  分片上传会话 ID
     * @throws StorageException 对象存储调用失败时抛出
     */
    void abortMultipartUpload(String objectKey, String uploadId);

    /**
     * 生成对象 GET 预签名地址。
     *
     * @param objectKey 对象存储路径
     * @param expiry    地址有效期
     * @return GET 预签名地址
     * @throws StorageException 对象存储调用失败时抛出
     */
    String presignGetUrl(String objectKey, Duration expiry);

    /**
     * 读取对象开头最多 {@code maxBytes} 字节，用于文件真实类型检测。
     *
     * @param objectKey 对象存储路径
     * @param maxBytes  最多读取的字节数，必须大于 0
     * @return 对象开头字节，空对象返回空数组
     * @throws StorageException 对象存储调用失败或读取流失败时抛出
     */
    byte[] readObjectPrefix(String objectKey, int maxBytes);

    /**
     * 查询对象信息。
     *
     * @param objectKey 对象存储路径
     * @return 对象信息
     * @throws StorageException 对象存储调用失败时抛出
     */
    StorageObjectInfo statObject(String objectKey);

    /**
     * 删除对象。
     *
     * @param objectKey 对象存储路径
     * @throws StorageException 对象存储调用失败时抛出
     */
    void removeObject(String objectKey);
}
