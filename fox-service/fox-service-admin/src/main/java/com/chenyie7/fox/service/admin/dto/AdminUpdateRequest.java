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
    @NotNull
    private Long id;

    @Schema(description = "昵称，最大 50 位，传入时不能为空白，不传则不修改", example = "管理员",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50)
    @Pattern(regexp = "^.*\\S.*$")
    private String nickname;

    @Schema(description = "头像相对路径，需以 / 开头且符合资源路径白名单，最大 500 位；不传则不修改",
            example = "/avatar/default.png", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500)
    @Pattern(regexp = ResourcePathValidator.OPTIONAL_REGEX)
    private String avatarUrl;
}
