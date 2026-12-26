package com.chenyie7.fox.service.file.service;

import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 上传任务对外业务编号生成器：生成不暴露数据库主键的随机编号。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Component
public class FileNoGenerator {

    /**
     * 生成上传任务业务编号。
     *
     * @return 32 位小写十六进制编号
     */
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
