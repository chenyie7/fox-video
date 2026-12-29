package com.chenyie7.fox.service.auth.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端登录成功返回结果。
 */
@Getter
@Setter
@Schema(description = "管理员登录成功返回结果")
public class AdminLoginVO {

    @Schema(description = "登录令牌，直接填入 fox-admin-token 请求头，不需要 Bearer 前缀",
            example = "eyJhbGciOiJIUzI1NiJ9.eyJsb2dpbklkIjoxfQ.signature",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String token;

    @Schema(description = "登录令牌对应的请求头名称", example = "fox-admin-token",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String tokenName;

    @Schema(description = "登录管理员信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private AdminVO admin;
}
