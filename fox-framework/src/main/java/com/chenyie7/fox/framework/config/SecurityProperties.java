package com.chenyie7.fox.framework.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 项目安全配置：用户端与管理端各自的登录参数和免登录白名单。
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "fox.security")
public class SecurityProperties {

    private Account user = new Account();

    private Account admin = new Account();

    @Getter
    @Setter
    public static class Account {

        /**
         * token 请求头名称
         */
        private String tokenName;

        /**
         * 登录有效期
         */
        private Duration timeout;

        /**
         * 无操作过期时间
         */
        private Duration activeTimeout;

        /**
         * 活跃时是否自动续期
         */
        private boolean autoRenew = true;

        /**
         * 是否允许同账号并发登录
         */
        private boolean concurrent = true;

        /**
         * 是否从请求头读取 token
         */
        private boolean readHeader = true;

        /**
         * 是否从 Cookie 读取 token
         */
        private boolean readCookie = false;

        /**
         * 是否从请求体读取 token
         */
        private boolean readBody = false;

        /**
         * 免登录路径白名单
         */
        private List<String> whiteList = new ArrayList<>();
    }
}
