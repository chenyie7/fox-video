package com.chenyie7.fox.framework.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 配置。
 */
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(ApiDocProperties.class)
public class OpenApiConfig {

    private static final String TOKEN_SCHEME_NAME = "fox-token";

    private final ApiDocProperties apiDocProperties;

    @Bean
    public OpenAPI openAPI() {
        SecurityScheme tokenScheme = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name(apiDocProperties.getTokenName())
                .description("登录后获取的 JWT，直接填入 token 字符串，不需要 Bearer 前缀");

        return new OpenAPI()
                .info(new Info()
                        .title(apiDocProperties.getTitle())
                        .description(apiDocProperties.getDescription())
                        .version(apiDocProperties.getVersion()))
                .components(new Components().addSecuritySchemes(TOKEN_SCHEME_NAME, tokenScheme))
                .addSecurityItem(new SecurityRequirement().addList(TOKEN_SCHEME_NAME));
    }
}
