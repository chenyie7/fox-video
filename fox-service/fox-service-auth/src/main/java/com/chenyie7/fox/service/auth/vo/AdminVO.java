package com.chenyie7.fox.service.auth.vo;

import com.chenyie7.fox.service.admin.entity.Admin;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 登录返回的管理员信息。管理端允许返回主键 ID，但统一转为字符串避免前端精度丢失。
 */
@Getter
@ToString
@Setter
@Schema(description = "登录返回的管理员信息")
public class AdminVO {

    /**
     * 管理员主键 ID（字符串形式）
     */
    @Schema(description = "管理员主键 ID（字符串形式，避免前端精度丢失）", example = "10001",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String id;

    /**
     * 用户名
     */
    @Schema(description = "登录用户名", example = "admin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    /**
     * 昵称
     */
    @Schema(description = "管理员昵称", example = "超级管理员", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;

    /**
     * 头像地址
     */
    @Schema(description = "头像完整访问地址，由 base-url 与头像相对路径拼接；无有效头像时为空串",
            example = "https://cdn.example.com/static/avatar/default.png",
            requiredMode = Schema.RequiredMode.REQUIRED)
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
