package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 创建管理员请求。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
public class AdminCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过 50 位")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    private String password;

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;

    @Size(max = 500, message = "头像地址长度不能超过 500 位")
    @Pattern(regexp = ResourcePathValidator.OPTIONAL_REGEX, message = ResourcePathValidator.INVALID_PATH_MESSAGE)
    private String avatarUrl;

    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "角色数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> roleIds;
}
