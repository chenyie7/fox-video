package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Admin;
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
public class AccountVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    private Integer status;

    private LocalDateTime lastLoginTime;

    private LocalDateTime createTime;

    private List<Long> roleIds;

    private List<String> roleCodes;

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
