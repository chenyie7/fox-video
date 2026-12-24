package com.chenyie7.fox.service.auth.dto;

import com.chenyie7.fox.service.auth.enums.SmsScene;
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
public class SendSmsCodeRequest {

    @NotBlank(message = "区号不能为空")
    @Pattern(regexp = "^\\+\\d{1,6}$", message = "区号格式不正确")
    private String areaCode;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^\\d{1,20}$", message = "手机号格式不正确")
    private String phone;

    @NotNull(message = "验证码场景不能为空")
    private SmsScene scene;
}
