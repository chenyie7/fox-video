package com.chenyie7.fox.service.auth.dto;

import com.chenyie7.fox.service.auth.enums.SmsSceneEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/**
 * 发送短信验证码请求。
 */
@Getter
@Setter
@Schema(description = "发送短信验证码请求")
public class SendSmsCodeRequest {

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

    @NotNull
    @Schema(description = "验证码使用场景：LOGIN 登录/自动注册，REGISTER 注册，RESET_PASSWORD 重置密码",
            example = "LOGIN", requiredMode = Schema.RequiredMode.REQUIRED)
    private SmsSceneEnum scene;
}
