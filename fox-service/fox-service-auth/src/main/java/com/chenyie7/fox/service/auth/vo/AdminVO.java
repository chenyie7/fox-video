package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.service.admin.entity.Admin;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 登录返回的管理员信息。主键 ID 通过 Jackson 序列化为字符串，避免前端精度丢失。
 */
@Getter
@Setter
@ToString
public class AdminVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    public static AdminVO from(Admin admin, String avatarUrl) {
        AdminVO vo = new AdminVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setAvatarUrl(avatarUrl);
        return vo;
    }
}
