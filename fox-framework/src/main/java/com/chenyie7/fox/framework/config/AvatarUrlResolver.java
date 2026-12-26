package com.chenyie7.fox.framework.config;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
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
     * 校验相对路径并拼接访问前缀；空值或不符合白名单的脏数据归一为空串。
     */
    public String resolve(String avatarPath) {
        if (!ResourcePathValidator.isValid(avatarPath)) {
            return "";
        }
        String base = avatarProperties.getBaseUrl();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + avatarPath;
    }
}
