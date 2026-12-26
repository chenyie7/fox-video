package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Role;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 角色详情：包含已分配的菜单 ID 列表。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString(callSuper = true)
public class RoleDetailVO extends RoleVO {

    private List<Long> menuIds;

    public static RoleDetailVO from(Role role, List<Long> menuIds) {
        RoleDetailVO vo = new RoleDetailVO();
        vo.setId(role.getId());
        vo.setRoleCode(role.getRoleCode());
        vo.setRoleName(role.getRoleName());
        vo.setDescription(role.getDescription());
        vo.setStatus(role.getStatus());
        vo.setIsBuiltin(role.getIsBuiltin());
        vo.setSortOrder(role.getSortOrder());
        vo.setDataScope(role.getDataScope());
        vo.setCreateTime(role.getCreateTime());
        vo.setUpdateTime(role.getUpdateTime());
        vo.setMenuIds(menuIds == null ? new ArrayList<>() : new ArrayList<>(menuIds));
        return vo;
    }
}
