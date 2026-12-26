package com.chenyie7.fox.service.admin.security;

import cn.dev33.satoken.stp.StpLogic;
import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 获取当前登录管理员 ID。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Component
public class CurrentAdminProvider {

    private final StpLogic adminStpLogic;

    @Autowired
    public CurrentAdminProvider() {
        this(StpKit.ADMIN);
    }

    CurrentAdminProvider(StpLogic adminStpLogic) {
        this.adminStpLogic = adminStpLogic;
    }

    public Long getAdminId() {
        return adminStpLogic.getLoginIdAsLong();
    }
}
