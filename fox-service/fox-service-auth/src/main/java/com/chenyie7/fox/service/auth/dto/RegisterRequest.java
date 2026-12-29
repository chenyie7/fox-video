package com.chenyie7.fox.service.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户注册请求。
 */
@Getter
@Setter
@Schema(description = "用户注册请求")
public class RegisterRequest {

    @NotBlank(message = "区号不能为空")
    @Pattern(regexp = "^\\+\\d{1,6}$", message = "区号格式不正确")
    @Schema(description = "手机号区号，「+」加 1-6 位数字", example = "+86",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String areaCode;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^\\d{1,20}$", message = "手机号格式不正确")
    @Schema(description = "手机号，1-20 位数字", example = "13800138000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码格式不正确")
    @Schema(description = "短信验证码，6 位数字，需为 REGISTER 场景验证码", example = "123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String code;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    @Schema(description = "登录密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    @Schema(description = "昵称，最大 50 位；为空时默认取「用户」+ 手机号后四位", example = "视频达人",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String nickname;
}
