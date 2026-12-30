package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "创建角色请求")
public class RoleCreateRequest {

    @Schema(description = "角色编码，小写字母或数字开头，可含下划线、短横线，最大 50 位，全局唯一",
            example = "content_admin", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = AdminConstants.ROLE_CODE_REQUEST_REGEX)
    private String roleCode;

    @Schema(description = "角色名称，最大 50 位", example = "内容管理员",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 50)
    private String roleName;

    @Schema(description = "角色描述，最大 255 位，可空", example = "负责内容审核",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 255)
    private String description;

    @Schema(description = "排序值，默认 0", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer sortOrder;

    @Schema(description = "数据权限范围，最大 20 位，默认 ALL（预留字段，不参与数据过滤）", example = "ALL",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20)
    private String dataScope;

    @Schema(description = "菜单ID列表，最多 200 个，可空", example = "10001,10002",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = AdminConstants.MAX_BATCH_SIZE)
    private List<Long> menuIds;
}
