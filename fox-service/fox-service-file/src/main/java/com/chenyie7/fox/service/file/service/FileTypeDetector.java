package com.chenyie7.fox.service.file.service;

/**
 * 文件真实类型检测接口：基于文件内容字节识别 MIME 类型。
 *
 * @author chenyie7
 * @date 2026/12/27
 */
public interface FileTypeDetector {

    /**
     * 根据文件内容前缀识别 MIME 类型。
     *
     * @param content 文件内容字节，可为空
     * @return 小写且不带参数的 MIME 类型；空内容或无法识别时返回 application/octet-stream
     */
    String detect(byte[] content);
}
