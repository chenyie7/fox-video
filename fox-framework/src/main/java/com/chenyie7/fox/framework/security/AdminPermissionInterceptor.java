package com.chenyie7.fox.framework.security;

import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.stp.StpLogic;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理端权限拦截器：按路径约定 /admin/{模块}/{动作} 推导权限码 模块:动作，统一调用 Sa-Token 鉴权。
 * <p>
 * 仅 /admin/auth/me、/admin/auth/menus、/admin/auth/logout 仅需登录，其余路径无权限点默认拒绝。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
public class AdminPermissionInterceptor implements HandlerInterceptor {

    /**
     * 仅需登录的例外路径
     */
    public static final Set<String> LOGIN_ONLY_PATHS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "/admin/auth/me",
            "/admin/auth/menus",
            "/admin/auth/logout")));

    private static final Pattern PERMISSION_PATH_PATTERN =
            Pattern.compile("^/admin/([a-z0-9][a-z0-9-]*)/([a-z0-9][a-z0-9-]*)$");

    private final StpLogic adminStpLogic;

    public AdminPermissionInterceptor() {
        this(StpKit.ADMIN);
    }

    public AdminPermissionInterceptor(StpLogic adminStpLogic) {
        this.adminStpLogic = adminStpLogic;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        adminStpLogic.checkLogin();
        String path = resolvePath(request);
        if (LOGIN_ONLY_PATHS.contains(path)) {
            return true;
        }
        String permission = derivePermission(path);
        if (permission == null) {
            throw new NotPermissionException("unknown", StpKit.ADMIN_TYPE);
        }
        adminStpLogic.checkPermission(permission);
        return true;
    }

    /**
     * 解析请求路径（去掉 contextPath 与末尾斜杠）。
     */
    static String resolvePath(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path == null) {
            return "";
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (path.isEmpty()) {
            return "/";
        }
        while (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    /**
     * 按路径约定推导权限码；不符合 /admin/{模块}/{动作} 约定时返回 null。
     */
    static String derivePermission(String path) {
        if (path == null) {
            return null;
        }
        Matcher matcher = PERMISSION_PATH_PATTERN.matcher(path);
        if (!matcher.matches()) {
            return null;
        }
        return matcher.group(1) + ":" + matcher.group(2);
    }
}
