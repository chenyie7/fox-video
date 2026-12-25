package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建角色请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class RoleCreateRequest {

    @NotBlank(message = "角色编码不能为空")
    @Size(max = 50, message = "角色编码长度不能超过 50 位")
    @Pattern(regexp = AdminConstants.ROLE_CODE_REQUEST_REGEX,
            message = "角色编码只能包含小写字母、数字、下划线和短横线")
    private String roleCode;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 50, message = "角色名称长度不能超过 50 位")
    private String roleName;

    @Size(max = 255, message = "角色描述长度不能超过 255 位")
    private String description;

    private Integer sortOrder;

    @Size(max = 20, message = "数据权限范围长度不能超过 20 位")
    private String dataScope;

    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "菜单数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> menuIds;
}
