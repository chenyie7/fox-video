package com.chenyie7.fox.service.admin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 通用 ID 请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class IdRequest {

    @NotNull(message = "ID不能为空")
    private Long id;
}
