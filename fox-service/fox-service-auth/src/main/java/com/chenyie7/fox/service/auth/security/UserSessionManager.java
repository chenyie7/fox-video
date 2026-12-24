package com.chenyie7.fox.service.auth.security;

import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.stereotype.Component;

/**
 * 用户端登录态操作封装，便于业务层测试。
 */
@Component
public class UserSessionManager {

    /**
     * 登录并返回 token。
     */
    public String login(Long userId) {
        StpKit.USER.login(userId);
        return StpKit.USER.getTokenValue();
    }

    /**
     * 退出当前用户登录态。
     */
    public void logout() {
        StpKit.USER.logout();
    }
}
