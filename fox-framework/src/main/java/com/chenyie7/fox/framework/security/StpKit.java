package com.chenyie7.fox.framework.security;

import cn.dev33.satoken.jwt.StpLogicJwtForSimple;
import cn.dev33.satoken.stp.StpLogic;

/**
 * Sa-Token 多账号体系入口。
 * <p>
 * 用户端和管理端各用一套独立的 StpLogic，loginType 不同，token 互不通用。
 */
public final class StpKit {

    /**
     * 用户端账号类型
     */
    public static final String USER_TYPE = "user";

    /**
     * 管理端账号类型
     */
    public static final String ADMIN_TYPE = "admin";

    /**
     * 用户端登录逻辑（JWT + Redis 登录态）
     */
    public static final StpLogic USER = new StpLogicJwtForSimple(USER_TYPE);

    /**
     * 管理端登录逻辑（JWT + Redis 登录态）
     */
    public static final StpLogic ADMIN = new StpLogicJwtForSimple(ADMIN_TYPE);

    private StpKit() {
    }
}
