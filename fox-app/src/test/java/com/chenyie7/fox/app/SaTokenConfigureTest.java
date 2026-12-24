package com.chenyie7.fox.app;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import com.chenyie7.fox.framework.security.StpKit;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = "server.port=18080")
class SaTokenConfigureTest {

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void shouldUseRedisDaoAndSeparateUserAndAdminTokens() throws Exception {
        assertTrue(SaManager.getSaTokenDao() instanceof SaTokenDaoForRedisTemplate,
                "Sa-Token 登录态应存储到 Redis");

        // 未登录访问 /api/** 返回 A11000
        String noTokenBody = get("/api/test/me", null, null);
        assertTrue(noTokenBody.contains("\"code\":\"A11000\""), noTokenBody);

        // 用户登录，拿到 JWT
        String userLoginBody = get("/api/auth/register", null, null);
        String userToken = extractToken(userLoginBody);
        assertTrue(userToken.split("\\.").length == 3, "用户端 token 应为 JWT: " + userToken);

        // 带用户 token 访问用户端接口成功
        String userMeBody = get("/api/test/me", "fox-user-token", userToken);
        assertTrue(userMeBody.contains("\"code\":\"00000\"") && userMeBody.contains("10001"), userMeBody);

        // 用户 token 放到管理端请求头不能通过
        String wrongAdminBody = get("/admin/test/me", "fox-admin-token", userToken);
        assertTrue(wrongAdminBody.contains("\"code\":\"A11000\""), wrongAdminBody);

        // 管理员登录
        String adminLoginBody = get("/admin/auth/login", null, null);
        String adminToken = extractToken(adminLoginBody);
        assertTrue(adminToken.split("\\.").length == 3, "管理端 token 应为 JWT: " + adminToken);

        String adminMeBody = get("/admin/test/me", "fox-admin-token", adminToken);
        assertTrue(adminMeBody.contains("\"code\":\"00000\"") && adminMeBody.contains("20001"), adminMeBody);

        // 管理员 token 放到用户端请求头不能通过
        String wrongUserBody = get("/api/test/me", "fox-user-token", adminToken);
        assertTrue(wrongUserBody.contains("\"code\":\"A11000\""), wrongUserBody);

        // 清理登录态
        StpKit.USER.kickout(10001L);
        StpKit.ADMIN.kickout(20001L);
    }

    private String get(String path, String headerName, String headerValue) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:18080" + path)).GET();
        if (headerName != null) {
            builder.header(headerName, headerValue);
        }
        HttpResponse<String> response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        return response.body();
    }

    private String extractToken(String body) {
        String marker = "\"token\":\"";
        int start = body.indexOf(marker);
        assertTrue(start >= 0, "响应中没有 token: " + body);
        int valueStart = start + marker.length();
        int end = body.indexOf('"', valueStart);
        String token = body.substring(valueStart, end);
        assertNotNull(token);
        return token;
    }
}
