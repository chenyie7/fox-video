package com.chenyie7.fox.service.user.api;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户简要信息，供其他模块展示作者等场景使用，不包含手机号等敏感字段。
 *
 * @author chenyie7
 * @date 2026/12/28
 */
@Getter
@Setter
@ToString
public class UserBriefVO {

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像相对路径，由调用方拼接访问前缀
     */
    private String avatarUrl;
}
