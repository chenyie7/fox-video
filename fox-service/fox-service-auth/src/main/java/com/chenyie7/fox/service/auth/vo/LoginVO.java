package com.chenyie7.fox.service.auth.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 登录成功返回结果。
 */
@Getter
@Setter
public class LoginVO {

    private String token;

    private String tokenName;

    private UserVO user;
}
