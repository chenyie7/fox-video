package com.chenyie7.fox.service.user.dto;

import com.chenyie7.fox.framework.validation.ResourcePathValidator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改个人资料请求。字段为空表示不修改。
 */
@Getter
@Setter
@Schema(description = "修改个人资料请求，字段为空表示不修改")
public class UpdateProfileRequest {

    @Size(max = 50)
    @Pattern(regexp = "^.*\\S.*$")
    @Schema(description = "昵称，最大 50 位，不能为空白；为空表示不修改；保存时去除首尾空白",
            example = "视频达人", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String nickname;

    @Size(max = 500)
    @Pattern(regexp = ResourcePathValidator.REGEX)
    @Schema(description = "头像相对路径，需以 / 开头，仅允许字母、数字、._~-/，不能包含 .. 或 //、百分号编码、"
            + "反斜杠或查询串，最大 500 位；为空表示不修改",
            example = "/avatar/10001.png", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private String avatarUrl;
}
