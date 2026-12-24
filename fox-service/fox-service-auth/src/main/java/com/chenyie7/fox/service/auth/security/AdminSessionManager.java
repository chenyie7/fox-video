package com.chenyie7.fox.service.auth.security;

import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.stereotype.Component;

/**
 * 管理端登录态操作封装，便于业务层测试。
 */
@Component
public class AdminSessionManager {

    /**
     * 登录并返回 token。
     */
    public String login(Long adminId) {
        StpKit.ADMIN.login(adminId);
        return StpKit.ADMIN.getTokenValue();
    }

    /**
     * 退出当前管理员登录态。
     */
    public void logout() {
        StpKit.ADMIN.logout();
    }
}
