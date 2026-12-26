package com.chenyie7.fox.service.admin.security;

import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理员鉴权快照：启用角色编码与权限码。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class AdminAuthSnapshot {

    private List<String> roles;

    private List<String> perms;

    public AdminAuthSnapshot(List<String> roles, List<String> perms) {
        this.roles = roles == null ? new ArrayList<>(0) : new ArrayList<>(roles);
        this.perms = perms == null ? new ArrayList<>(0) : new ArrayList<>(perms);
    }
}
