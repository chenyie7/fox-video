package com.chenyie7.fox.framework.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * 头像相关配置。
 */
@Getter
@Setter
@Component
@Validated
@ConfigurationProperties(prefix = "fox.avatar")
public class AvatarProperties {

    /**
     * 头像访问地址前缀（CDN 或对象存储域名），与数据库保存的相对路径拼接后返回给前端
     */
    @NotBlank(message = "头像访问地址前缀不能为空")
    private String baseUrl;

    /**
     * 新用户和管理员的默认头像相对路径
     */
    @NotBlank(message = "默认头像路径不能为空")
    private String defaultPath;

    /**
     * 将数据库中保存的相对路径拼接为完整访问地址。
     */
    public String resolveUrl(String avatarPath) {
        if (avatarPath == null || avatarPath.isBlank()) {
            return avatarPath;
        }
        if (avatarPath.startsWith("http://") || avatarPath.startsWith("https://")) {
            return avatarPath;
        }
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String path = avatarPath.startsWith("/") ? avatarPath.substring(1) : avatarPath;
        return base + "/" + path;
    }
}
