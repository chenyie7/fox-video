package com.chenyie7.fox.framework.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 头像配置启用。
 */
@Configuration
@EnableConfigurationProperties(AvatarProperties.class)
public class AvatarConfig {
}
