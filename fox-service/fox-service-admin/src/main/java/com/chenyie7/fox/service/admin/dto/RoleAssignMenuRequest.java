package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 给角色分配菜单请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "给角色分配菜单请求")
public class RoleAssignMenuRequest {

    @Schema(description = "角色ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色ID不能为空")
    private Long roleId;

    @Schema(description = "菜单ID列表，最多 200 个，全量覆盖角色已有菜单；空数组表示清空",
            example = "10001,10002", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "菜单列表不能为空")
    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "菜单数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> menuIds;
}
