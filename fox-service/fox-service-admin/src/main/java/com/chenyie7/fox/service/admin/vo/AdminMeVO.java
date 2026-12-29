package com.chenyie7.fox.service.admin.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 当前管理员信息：资料、角色码与权限码。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "当前管理员信息：资料、角色码与权限码")
public class AdminMeVO {

    @Schema(description = "管理员ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "登录用户名", example = "admin01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String username;

    @Schema(description = "昵称", example = "管理员", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;

    @Schema(description = "头像完整访问地址（由相对路径拼接 base-url），无有效头像时为空串",
            example = "https://cdn.example.com/avatar/default.png",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String avatarUrl;

    @Schema(description = "启用角色编码列表，无角色时为空数组", example = "super_admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> roles;

    @Schema(description = "权限码列表，无权限时为空数组", example = "account:list",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> perms;
}
