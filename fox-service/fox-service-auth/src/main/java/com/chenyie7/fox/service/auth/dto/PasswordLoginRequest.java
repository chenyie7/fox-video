package com.chenyie7.fox.service.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 密码登录请求。
 */
@Getter
@Setter
@Schema(description = "密码登录请求")
public class PasswordLoginRequest {

    @NotBlank
    @Pattern(regexp = "^\\+\\d{1,6}$")
    @Schema(description = "手机号区号，「+」加 1-6 位数字", example = "+86",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String areaCode;

    @NotBlank
    @Pattern(regexp = "^\\d{1,20}$")
    @Schema(description = "手机号，1-20 位数字", example = "13800138000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    @NotBlank
    @Size(min = 8, max = 32)
    @Schema(description = "登录密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
