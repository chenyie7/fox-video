package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "更新角色请求，字段为 null 表示不修改")
public class RoleUpdateRequest {

    @Schema(description = "角色ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色ID不能为空")
    private Long id;

    @Schema(description = "角色名称，最大 50 位，传入时不能为空白", example = "内容管理员",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "角色名称长度不能超过 50 位")
    @Pattern(regexp = "^.*\\S.*$", message = "角色名称不能为空")
    private String roleName;

    @Schema(description = "角色描述，最大 255 位，传空串表示清空", example = "负责内容审核",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 255, message = "角色描述长度不能超过 255 位")
    private String description;

    @Schema(description = "排序值", example = "0", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Integer sortOrder;

    @Schema(description = "数据权限范围，最大 20 位，传空或纯空白时不修改", example = "ALL",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 20, message = "数据权限范围长度不能超过 20 位")
    private String dataScope;

    @Schema(description = "菜单ID列表，最多 200 个；传入时全量覆盖角色已有菜单，空数组表示清空",
            example = "10001,10002", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "菜单数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> menuIds;
}
