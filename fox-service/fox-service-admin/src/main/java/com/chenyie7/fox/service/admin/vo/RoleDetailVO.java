package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "角色详情：包含已分配的菜单 ID 列表")
public class RoleDetailVO extends RoleVO {

    @Schema(description = "角色已分配菜单ID列表，按升序去重，无菜单时为空数组", example = "10001,10002",
            requiredMode = Schema.RequiredMode.REQUIRED)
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
