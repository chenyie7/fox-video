package com.chenyie7.fox.service.file.config;

import com.chenyie7.fox.service.file.service.FileTypeDetector;
import com.chenyie7.fox.service.file.service.TikaFileTypeDetector;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件模块配置。
 *
 * @author chenyie7
 * @date 2026/12/25
 */
@Configuration
@EnableConfigurationProperties(FileUploadProperties.class)
public class FileUploadConfig {

    /**
     * 文件上传模块使用的时钟，便于单元测试固定时间。
     *
     * @return 系统默认时区时钟
     */
    @Bean
    public Clock fileUploadClock() {
        return Clock.systemDefaultZone();
    }

    /**
     * 文件真实类型检测器，基于 Tika 魔数检测，便于单元测试替换。
     *
     * @return 文件类型检测器
     */
    @Bean
    public FileTypeDetector fileTypeDetector() {
        return new TikaFileTypeDetector();
    }
}
