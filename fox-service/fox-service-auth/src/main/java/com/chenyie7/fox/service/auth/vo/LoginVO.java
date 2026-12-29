package com.chenyie7.fox.service.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录成功返回结果。
 */
@Getter
@Setter
@Schema(description = "登录成功返回结果")
public class LoginVO {

    @Schema(description = "登录令牌，直接填入 fox-user-token 请求头，不需要 Bearer 前缀",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJsb2dpbklkIjoxfQ.signature",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String token;

    @Schema(description = "登录令牌对应的请求头名称", example = "fox-user-token",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String tokenName;

    @Schema(description = "登录用户信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private UserVO user;
}
