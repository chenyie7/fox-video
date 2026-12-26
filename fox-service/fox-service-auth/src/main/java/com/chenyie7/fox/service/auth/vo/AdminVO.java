package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.service.admin.entity.Admin;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 登录返回的管理员信息。管理端允许返回主键 ID，但统一转为字符串避免前端精度丢失。
 */
@Getter
@ToString
@Setter
public class AdminVO {

    /**
     * 管理员主键 ID（字符串形式）
     */
    private String id;

    /**
     * 用户名
     */
    private String username;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像地址
     */
    private String avatarUrl;

    /**
     * 由管理员实体构建登录管理员信息，主键 ID 转为字符串。
     *
     * @param admin 管理员实体
     * @param avatarUrl 头像地址
     * @return 登录管理员信息
     */
    public static AdminVO from(Admin admin, String avatarUrl) {
        AdminVO vo = new AdminVO();
        vo.setId(admin.getId() == null ? null : String.valueOf(admin.getId()));
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setAvatarUrl(avatarUrl);
        return vo;
    }
}
