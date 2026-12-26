package com.chenyie7.fox.service.user.vo;

import com.chenyie7.fox.service.user.entity.User;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 用户资料展示结果。用户端不返回数据库主键 ID。
 */
@Getter
@ToString
@Setter
public class UserProfileVO {

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像地址
     */
    private String avatarUrl;

    /**
     * 由用户实体构建展示结果（不暴露主键 ID）。
     *
     * @param user 用户实体
     * @param avatarUrl 头像地址
     * @return 用户资料展示结果
     */
    public static UserProfileVO from(User user, String avatarUrl) {
        UserProfileVO vo = new UserProfileVO();
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(avatarUrl);
        return vo;
    }
}
