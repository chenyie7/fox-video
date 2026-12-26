package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.service.user.entity.User;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 登录返回的用户信息。用户端不返回数据库主键 ID。
 */
@Getter
@ToString
@Setter
public class UserVO {

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像地址
     */
    private String avatarUrl;

    /**
     * 由用户实体构建登录用户信息（不暴露主键 ID）。
     *
     * @param user 用户实体
     * @param avatarUrl 头像地址
     * @return 登录用户信息
     */
    public static UserVO from(User user, String avatarUrl) {
        UserVO vo = new UserVO();
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(avatarUrl);
        return vo;
    }
}
