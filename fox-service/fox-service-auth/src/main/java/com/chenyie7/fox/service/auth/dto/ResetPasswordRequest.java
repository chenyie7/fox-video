package com.chenyie7.fox.service.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 短信验证码重置密码请求。
 */
@Getter
@Setter
@Schema(description = "短信验证码重置密码请求")
public class ResetPasswordRequest {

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
    @Pattern(regexp = "^\\d{6}$")
    @Schema(description = "短信验证码，6 位数字，需为 RESET_PASSWORD 场景验证码", example = "123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    @NotBlank
    @Size(min = 8, max = 32)
    @Schema(description = "新密码，长度 8-32 位，重置后旧密码失效", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String newPassword;
}
