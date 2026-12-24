package com.chenyie7.fox.framework.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 接口文档配置。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "fox.api-doc")
public class ApiDocProperties {

    /**
     * 文档标题
     */
    private String title = "FoxVideo 接口文档";

    /**
     * 文档描述
     */
    private String description = "";

    /**
     * 文档版本
     */
    private String version = "1.0.0";

    /**
     * 认证 token 所在的请求头名称
     */
    private String tokenName = "fox-user-token";
}
