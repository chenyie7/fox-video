package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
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
public class AdminUpdateRequest {

    @NotNull(message = "管理员ID不能为空")
    private Long id;

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    @Pattern(regexp = "^.*\\S.*$", message = "昵称不能为空")
    private String nickname;

    @Size(max = 500, message = "头像地址长度不能超过 500 位")
    @Pattern(regexp = ResourcePathValidator.OPTIONAL_REGEX, message = AdminConstants.AVATAR_PATH_MESSAGE)
    private String avatarUrl;
}
