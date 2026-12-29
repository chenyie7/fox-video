package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 更新管理员请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "更新管理员资料请求，字段为 null 表示不修改")
public class AdminUpdateRequest {

    @Schema(description = "管理员ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "管理员ID不能为空")
    private Long id;

    @Schema(description = "昵称，最大 50 位，传入时不能为空白，不传则不修改", example = "管理员",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "昵称长度不能超过 50 位")
    @Pattern(regexp = "^.*\\S.*$", message = "昵称不能为空")
    private String nickname;

    @Schema(description = "头像相对路径，需以 / 开头且符合资源路径白名单，最大 500 位；不传则不修改",
            example = "/avatar/default.png", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "头像地址长度不能超过 500 位")
    @Pattern(regexp = ResourcePathValidator.OPTIONAL_REGEX, message = ResourcePathValidator.INVALID_PATH_MESSAGE)
    private String avatarUrl;
}
