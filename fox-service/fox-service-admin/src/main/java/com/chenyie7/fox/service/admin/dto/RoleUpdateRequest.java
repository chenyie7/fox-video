package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 更新角色请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class RoleUpdateRequest {

    @NotNull(message = "角色ID不能为空")
    private Long id;

    @Size(max = 50, message = "角色名称长度不能超过 50 位")
    @Pattern(regexp = "^.*\\S.*$", message = "角色名称不能为空")
    private String roleName;

    @Size(max = 255, message = "角色描述长度不能超过 255 位")
    private String description;

    private Integer sortOrder;

    @Size(max = 20, message = "数据权限范围长度不能超过 20 位")
    private String dataScope;

    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "菜单数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> menuIds;
}
