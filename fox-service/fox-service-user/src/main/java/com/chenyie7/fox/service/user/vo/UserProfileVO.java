package com.chenyie7.fox.service.user.vo;

import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.service.user.entity.User;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户资料展示结果。
 */
@Getter
@Setter
public class UserProfileVO {

    private Long id;

    private String nickname;

    private String avatarUrl;

    public static UserProfileVO from(User user, AvatarProperties avatarProperties) {
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatarUrl(avatarProperties.resolveUrl(user.getAvatarUrl()));
        return vo;
    }
}
