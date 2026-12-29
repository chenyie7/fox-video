package com.chenyie7.fox.service.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员登录请求。
 */
@Getter
@Setter
@Schema(description = "管理员登录请求")
public class AdminLoginRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过 50 位")
    @Schema(description = "登录用户名，最大 50 位", example = "admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    @Schema(description = "登录密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
