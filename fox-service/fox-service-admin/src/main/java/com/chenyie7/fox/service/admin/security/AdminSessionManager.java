package com.chenyie7.fox.service.admin.security;

import cn.dev33.satoken.stp.StpLogic;
import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 管理端登录态操作封装，便于业务层测试。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Component
public class AdminSessionManager {

    private final StpLogic adminStpLogic;

    @Autowired
    public AdminSessionManager() {
        this(StpKit.ADMIN);
    }

    AdminSessionManager(StpLogic adminStpLogic) {
        this.adminStpLogic = adminStpLogic;
    }

    /**
     * 登录并返回 token。
     */
    public String login(Long adminId) {
        adminStpLogic.login(adminId);
        return adminStpLogic.getTokenValue();
    }

    /**
     * 退出当前管理员登录态。
     */
    public void logout() {
        adminStpLogic.logout();
    }

    /**
     * 强制指定管理员下线（禁用账号时使用）。
     */
    public void kickout(Long adminId) {
        adminStpLogic.kickout(adminId);
    }
}
