package com.chenyie7.fox.service.file.api;

/**
 * 文件模块跨模块接口：按文件编号校验并获取已完成上传的文件信息。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
public interface FileApi {

    /**
     * 获取指定用户某个场景下已完成上传的文件。
     * <p>
     * 文件不存在、已删除或不属于 userId 统一按文件不存在处理，不泄露他人文件；
     * 场景不等于传入 scene 报文件场景不匹配；状态不是已完成报文件尚未上传完成。
     *
     * @param userId 文件所属用户 ID
     * @param fileNo 上传任务业务编号
     * @param scene  期望的上传场景
     * @return 已完成文件信息
     */
    CompletedFileVO getCompletedFile(Long userId, String fileNo, String scene);
}
