package com.chenyie7.fox.service.auth.dto;

import com.chenyie7.fox.service.auth.enums.SmsScene;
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

    @NotNull(message = "验证码场景不能为空")
    @Schema(description = "验证码使用场景：LOGIN 登录/自动注册，REGISTER 注册，RESET_PASSWORD 重置密码",
            example = "LOGIN", requiredMode = Schema.RequiredMode.REQUIRED)
    private SmsScene scene;
}
