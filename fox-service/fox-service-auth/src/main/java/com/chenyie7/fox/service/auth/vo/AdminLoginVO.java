package com.chenyie7.fox.service.auth.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理端登录成功返回结果。
 */
@Getter
@Setter
public class AdminLoginVO {

    private String token;

    private String tokenName;

    private AdminVO admin;
}
