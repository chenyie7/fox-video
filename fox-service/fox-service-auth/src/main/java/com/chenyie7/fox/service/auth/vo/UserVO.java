package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.service.user.entity.User;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录返回的用户信息。
 */
@Getter
@Setter
public class UserVO {

    private Long id;

    private String nickname;

    private String avatarUrl;

    public static UserVO from(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(user.getAvatarUrl());
        return vo;
    }
}
