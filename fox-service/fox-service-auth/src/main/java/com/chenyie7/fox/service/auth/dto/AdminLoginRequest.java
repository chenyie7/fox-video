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

    @NotBlank
    @Size(max = 50)
    @Schema(description = "登录用户名，最大 50 位", example = "admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @NotBlank
    @Size(min = 8, max = 32)
    @Schema(description = "登录密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
