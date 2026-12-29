package com.chenyie7.fox.service.user.api;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户对外展示信息。
 */
@Getter
@Setter
@ToString
public class UserBrief {

    /**
     * 对外用户 uid
     */
    private Long uid;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像访问地址
     */
    private String avatarUrl;
}
