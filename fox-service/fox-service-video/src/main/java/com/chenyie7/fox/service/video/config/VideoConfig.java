package com.chenyie7.fox.service.video.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 视频模块配置启用。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Configuration
@EnableConfigurationProperties(VideoProperties.class)
public class VideoConfig {
}
