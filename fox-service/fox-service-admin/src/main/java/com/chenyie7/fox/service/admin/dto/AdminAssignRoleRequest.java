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
 * 给管理员分配角色请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "管理员角色分配请求")
public class AdminAssignRoleRequest {

    @Schema(description = "管理员ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "管理员ID不能为空")
    private Long adminId;

    @Schema(description = "角色ID列表，最多 200 个，去重后生效；空数组表示清空角色", example = "10001,10002",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "角色列表不能为空")
    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "角色数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> roleIds;
}
