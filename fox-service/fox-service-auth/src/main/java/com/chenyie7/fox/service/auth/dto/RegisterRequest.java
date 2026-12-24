package com.chenyie7.fox.service.auth.dto;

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
public class RegisterRequest {

    @NotBlank(message = "区号不能为空")
    @Pattern(regexp = "^\\+\\d{1,6}$", message = "区号格式不正确")
    private String areaCode;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^\\d{1,20}$", message = "手机号格式不正确")
    private String phone;

    @NotBlank(message = "验证码不能为空")
    @Pattern(regexp = "^\\d{6}$", message = "验证码格式不正确")
    private String code;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    private String password;

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;
}
