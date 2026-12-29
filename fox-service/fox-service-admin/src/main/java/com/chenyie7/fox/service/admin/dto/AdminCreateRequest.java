package com.chenyie7.fox.service.admin.dto;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import com.chenyie7.fox.service.admin.constant.AdminConstants;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "创建管理员请求")
public class AdminCreateRequest {

    @Schema(description = "登录用户名，最大 50 位，首尾空白会被去除，全局唯一", example = "admin01",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名长度不能超过 50 位")
    private String username;

    @Schema(description = "登录密码，长度 8-32 位", example = "Abc123456",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(min = 8, max = 32, message = "密码长度为 8-32 位")
    private String password;

    @Schema(description = "昵称，最大 50 位，为空时默认取用户名", example = "管理员",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 50, message = "昵称长度不能超过 50 位")
    private String nickname;

    @Schema(description = "头像相对路径，需以 / 开头且符合资源路径白名单，最大 500 位；为空时使用默认头像",
            example = "/avatar/default.png", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = 500, message = "头像地址长度不能超过 500 位")
    @Pattern(regexp = ResourcePathValidator.OPTIONAL_REGEX, message = ResourcePathValidator.INVALID_PATH_MESSAGE)
    private String avatarUrl;

    @Schema(description = "角色ID列表，最多 200 个，可空", example = "10001,10002",
            requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    @Size(max = AdminConstants.MAX_BATCH_SIZE, message = "角色数量不能超过 " + AdminConstants.MAX_BATCH_SIZE + " 个")
    private List<Long> roleIds;
}
