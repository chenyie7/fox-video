package com.chenyie7.fox.service.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 重置管理员密码请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@Schema(description = "重置管理员密码请求")
public class AdminResetPasswordRequest {

    @Schema(description = "管理员ID", example = "10001", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private Long id;

    @Schema(description = "新密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(min = 8, max = 32)
    private String newPassword;
}
