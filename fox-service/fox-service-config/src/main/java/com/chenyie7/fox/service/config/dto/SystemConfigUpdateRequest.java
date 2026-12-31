package com.chenyie7.fox.service.config.dto;

import com.chenyie7.fox.service.config.enums.SystemConfigKeyEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 更新系统配置请求：仅允许修改已有配置项的配置值。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@Getter
@Setter
@ToString
@Schema(description = "更新系统配置请求")
public class SystemConfigUpdateRequest {

    /**
     * 配置键，须为已存在的配置项
     */
    @Schema(description = "配置键，须为已存在的配置项", example = "coin.give.max-amount",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    private SystemConfigKeyEnum configKey;

    /**
     * 配置值（字符串表示）
     */
    @Schema(description = "配置值（字符串表示），按配置项类型与校验规则校验", example = "3",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(max = 500)
    private String configValue;
}
