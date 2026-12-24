package com.chenyie7.fox.service.user.security;

import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.stereotype.Component;

/**
 * 获取当前登录用户 ID。
 */
@Component
public class CurrentUserProvider {

    public Long getUserId() {
        return StpKit.USER.getLoginIdAsLong();
    }
}
