package com.chenyie7.fox.framework.config;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 头像地址解析：将数据库中保存的相对路径拼接为完整访问地址。
 */
@Component
@RequiredArgsConstructor
public class AvatarUrlResolver {

    private final AvatarProperties avatarProperties;

    /**
     * 相对路径拼接访问前缀；空值归一为空串。
     */
    public String resolve(String avatarPath) {
        if (avatarPath == null || avatarPath.isBlank()) {
            return "";
        }
        String base = avatarProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String path = avatarPath.startsWith("/") ? avatarPath.substring(1) : avatarPath;
        return base + "/" + path;
    }
}
