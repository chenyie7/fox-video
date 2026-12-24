package com.chenyie7.fox.app;

import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.security.StpKit;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 仅测试用的登录桩接口，用于验证 Sa-Token 双端配置。
 */
@RestController
public class TestAuthController {

    @GetMapping("/api/auth/register")
    public Result<Map<String, Object>> userLogin() {
        StpKit.USER.login(10001L);
        return Result.ok(tokenBody(StpKit.USER.getTokenValue()));
    }

    @GetMapping("/api/test/me")
    public Result<Long> userMe() {
        return Result.ok(StpKit.USER.getLoginIdAsLong());
    }

    @GetMapping("/admin/auth/login")
    public Result<Map<String, Object>> adminLogin() {
        StpKit.ADMIN.login(20001L);
        return Result.ok(tokenBody(StpKit.ADMIN.getTokenValue()));
    }

    @GetMapping("/admin/test/me")
    public Result<Long> adminMe() {
        return Result.ok(StpKit.ADMIN.getLoginIdAsLong());
    }

    private Map<String, Object> tokenBody(String token) {
        Map<String, Object> body = new HashMap<>();
        body.put("token", token);
        return body;
    }
}
