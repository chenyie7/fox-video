package com.chenyie7.fox.service.auth.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户登录凭证：区号 + 手机号 + 密码。
 */
@Getter
@Setter
@TableName("fox_user_auth")
public class UserAuth extends BaseEntity {

    /**
     * 关联的用户 ID
     */
    private Long userId;

    /**
     * 手机号区号
     */
    private String areaCode;

    /**
     * 登录手机号
     */
    private String phone;

    /**
     * BCrypt 密码密文，NULL 表示未设置密码
     */
    private String password;
}
