package com.chenyie7.fox.service.admin.dto;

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
public class AdminResetPasswordRequest {

    @NotNull(message = "管理员ID不能为空")
    private Long id;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    private String newPassword;
}
