package com.chenyie7.fox.service.admin.vo;

import com.chenyie7.fox.service.admin.entity.Role;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 角色信息。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "角色信息")
public class RoleVO {

    @Schema(description = "角色ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    @Schema(description = "角色编码", example = "content_admin", requiredMode = Schema.RequiredMode.REQUIRED)
    private String roleCode;

    @Schema(description = "角色名称", example = "内容管理员", requiredMode = Schema.RequiredMode.REQUIRED)
    private String roleName;

    @Schema(description = "角色描述，可空", example = "负责内容审核",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String description;

    @Schema(description = "状态：1 启用，0 禁用", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer status;

    @Schema(description = "是否内置：1 是，0 否", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer isBuiltin;

    @Schema(description = "排序值", example = "0", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @Schema(description = "数据权限范围，默认 ALL（预留字段，不参与数据过滤）", example = "ALL",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String dataScope;

    @Schema(description = "创建时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime createTime;

    @Schema(description = "更新时间", example = "2026-12-25T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime updateTime;

    public static RoleVO from(Role role) {
        RoleVO vo = new RoleVO();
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
        return vo;
    }
}
