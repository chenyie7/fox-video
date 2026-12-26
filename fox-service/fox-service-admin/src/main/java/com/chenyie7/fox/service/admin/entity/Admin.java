package com.chenyie7.fox.service.admin.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.chenyie7.fox.common.entity.BaseEntity;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员账号与登录凭证。
 */
@Getter
@Setter
@TableName("sys_admin")
public class Admin extends BaseEntity {

    /**
     * 登录用户名
     */
    private String username;

    /**
     * BCrypt 密码密文
     */
    private String password;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像相对路径
     */
    private String avatarUrl;

    /**
     * 状态：1 正常，0 禁用
     */
    private Integer status;

    /**
     * 最近登录时间，未登录过为 1970-01-01 00:00:00
     */
    private LocalDateTime lastLoginTime;
}
