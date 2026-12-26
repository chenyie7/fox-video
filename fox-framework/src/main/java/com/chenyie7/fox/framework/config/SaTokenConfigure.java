package com.chenyie7.fox.framework.config;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.config.SaTokenConfig;
import cn.dev33.satoken.interceptor.SaInterceptor;
import com.chenyie7.fox.framework.security.AdminPermissionInterceptor;
import com.chenyie7.fox.framework.security.StpKit;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sa-Token 配置：两套账号体系的登录态参数与路由拦截。
 */
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(SecurityProperties.class)
public class SaTokenConfigure implements WebMvcConfigurer {

    private static final String USER_PATH_PATTERNS = "/api/**";

    private static final String ADMIN_PATH_PATTERNS = "/admin/**";

    private final SecurityProperties securityProperties;

    private final SaTokenConfig saTokenConfig;

    @PostConstruct
    public void initStpLogic() {
        StpKit.USER.setConfig(buildConfig(securityProperties.getUser()));
        StpKit.ADMIN.setConfig(buildConfig(securityProperties.getAdmin()));
        SaManager.putStpLogic(StpKit.USER);
        SaManager.putStpLogic(StpKit.ADMIN);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 用户端：/api/** 默认需要 USER 登录
        registry.addInterceptor(new SaInterceptor(handle -> StpKit.USER.checkLogin()).isAnnotation(true))
                .addPathPatterns(USER_PATH_PATTERNS)
                .excludePathPatterns(securityProperties.getUser().getWhiteList());

        // 管理端：/admin/** 默认需要 ADMIN 登录
        registry.addInterceptor(new SaInterceptor(handle -> StpKit.ADMIN.checkLogin()).isAnnotation(true))
                .addPathPatterns(ADMIN_PATH_PATTERNS)
                .excludePathPatterns(securityProperties.getAdmin().getWhiteList());

        // 管理端：按 /admin/{模块}/{动作} 自动推导权限码并校验
        registry.addInterceptor(new AdminPermissionInterceptor())
                .addPathPatterns(ADMIN_PATH_PATTERNS)
                .excludePathPatterns(securityProperties.getAdmin().getWhiteList());
    }

    private SaTokenConfig buildConfig(SecurityProperties.Account account) {
        return new SaTokenConfig()
                .setTokenName(account.getTokenName())
                .setTimeout(account.getTimeout().toSeconds())
                .setActiveTimeout(account.getActiveTimeout().toSeconds())
                .setAutoRenew(account.isAutoRenew())
                .setIsConcurrent(account.isConcurrent())
                .setIsShare(false)
                .setIsReadHeader(account.isReadHeader())
                .setIsReadCookie(account.isReadCookie())
                .setIsReadBody(account.isReadBody())
                .setJwtSecretKey(saTokenConfig.getJwtSecretKey());
    }
}
