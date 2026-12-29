package com.chenyie7.fox.service.video.security;

import cn.dev33.satoken.stp.StpLogic;
import com.chenyie7.fox.framework.security.StpKit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 可选登录用户解析：免登录接口中已登录时返回用户 ID，未登录时返回 null 且不抛异常。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Component
public class OptionalCurrentUserProvider {

    private final StpLogic userStpLogic;

    @Autowired
    public OptionalCurrentUserProvider() {
        this(StpKit.USER);
    }

    OptionalCurrentUserProvider(StpLogic userStpLogic) {
        this.userStpLogic = userStpLogic;
    }

    /**
     * 获取当前登录用户 ID，未登录返回 null。
     */
    public Long getUserIdOrNull() {
        if (!userStpLogic.isLogin()) {
            return null;
        }
        return userStpLogic.getLoginIdAsLong();
    }
}
