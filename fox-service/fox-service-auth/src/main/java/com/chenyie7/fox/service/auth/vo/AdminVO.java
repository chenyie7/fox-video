package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.framework.config.AvatarProperties;
import com.chenyie7.fox.service.admin.entity.Admin;
import lombok.Getter;
import lombok.Setter;

/**
 * 登录返回的管理员信息。
 */
@Getter
@Setter
public class AdminVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    public static AdminVO from(Admin admin, AvatarProperties avatarProperties) {
        AdminVO vo = new AdminVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setAvatarUrl(avatarProperties.resolveUrl(admin.getAvatarUrl()));
        return vo;
    }
}
