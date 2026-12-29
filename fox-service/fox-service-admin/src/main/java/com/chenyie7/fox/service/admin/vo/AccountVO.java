package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Admin;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理员信息（列表与详情）。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "管理员信息（列表与详情）")
public class AccountVO {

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

    @Schema(description = "状态：1 正常，0 禁用", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    @Schema(description = "最近登录时间，未登录过为 1970-01-01T00:00:00", example = "2026-12-25T10:00:00",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime lastLoginTime;

    @Schema(description = "创建时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "角色ID列表，无角色时为空数组", example = "10001,10002",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> roleIds;

    @Schema(description = "角色编码列表，无角色时为空数组", example = "super_admin",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> roleCodes;

    @Schema(description = "角色名称列表，无角色时为空数组", example = "超级管理员",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> roleNames;

    public static AccountVO from(Admin admin, String avatarUrl) {
        AccountVO vo = new AccountVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setNickname(admin.getNickname());
        vo.setAvatarUrl(avatarUrl);
        vo.setStatus(admin.getStatus());
        vo.setLastLoginTime(admin.getLastLoginTime());
        vo.setCreateTime(admin.getCreateTime());
        vo.setRoleIds(new ArrayList<>());
        vo.setRoleCodes(new ArrayList<>());
        vo.setRoleNames(new ArrayList<>());
        return vo;
    }
}
