package com.chenyie7.fox.service.file.service;

import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.service.file.dto.CompleteUploadRequest;
import com.chenyie7.fox.service.file.dto.InitUploadRequest;
import com.chenyie7.fox.service.file.dto.SignPartsRequest;
import com.chenyie7.fox.service.file.vo.CompleteUploadVO;
import com.chenyie7.fox.service.file.vo.InitUploadVO;
import com.chenyie7.fox.service.file.vo.SignPartsVO;
import com.chenyie7.fox.service.file.vo.UploadedPartVO;
import java.util.List;

/**
 * 文件分片上传服务接口：初始化、签名、查询已传分片、合并完成与取消。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
public interface FileUploadService {

    /**
     * 初始化上传：校验场景、扩展名与大小，按扩展名取服务端 MIME 并创建分片上传任务。
     *
     * @param userId  当前登录用户 ID
     * @param request 初始化上传请求
     * @return 上传任务业务编号、分片大小与分片数量
     * @throws BizException 参数不合法或对象存储调用失败时抛出
     */
    InitUploadVO initUpload(Long userId, InitUploadRequest request);

    /**
     * 为指定分片生成 PUT 预签名地址。
     *
     * @param userId  当前登录用户 ID
     * @param request 签名请求，包含上传任务业务编号与分片号列表
     * @return 分片预签名地址列表及有效期
     * @throws BizException 任务不可上传、分片号不合法或对象存储调用失败时抛出
     */
    SignPartsVO signParts(Long userId, SignPartsRequest request);

    /**
     * 查询对象存储实际已接收的分片，按分片号升序返回。
     *
     * @param userId 当前登录用户 ID
     * @param fileNo 上传任务业务编号
     * @return 已上传分片列表
     * @throws BizException 任务不可上传或对象存储调用失败时抛出
     */
    List<UploadedPartVO> listParts(Long userId, String fileNo);

    /**
     * 合并分片完成上传：校验分片、大小与真实文件类型后推进完成状态。
     * 重复提交已完成任务返回相同成功结果，不再重复合并与检测。
     *
     * @param userId  当前登录用户 ID
     * @param request 合并请求
     * @return 上传任务业务编号、可入库资源路径与临时访问地址
     * @throws BizException 分片不完整、ETag 不匹配、大小或类型不一致或状态不允许时抛出
     */
    CompleteUploadVO completeUpload(Long userId, CompleteUploadRequest request);

    /**
     * 取消上传：仅上传中的任务可取消，清理已传分片并标记已取消；重复取消幂等。
     *
     * @param userId 当前登录用户 ID
     * @param fileNo 上传任务业务编号
     * @throws BizException 任务不存在、无权操作、状态不允许或对象存储调用失败时抛出
     */
    void abortUpload(Long userId, String fileNo);
}
