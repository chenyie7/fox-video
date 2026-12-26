package com.chenyie7.fox.service.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 修改个人资料请求。字段为空表示不修改。
 */
@Getter
@Setter
public class UpdateProfileRequest {

    private static final String AVATAR_PATH_REGEX =
            "^(?!//)(?!.*(?:^|/)\\.\\.(?:/|$))/[A-Za-z0-9._~/-]+$";

    @Size(max = 50, message = "昵称长度不能超过 50 位")
    @Pattern(regexp = "^.*\\S.*$", message = "昵称不能为空")
    private String nickname;

    @Size(max = 500, message = "头像地址长度不能超过 500 位")
    @Pattern(regexp = AVATAR_PATH_REGEX,
            message = "头像地址必须为以 / 开头的相对路径，且只能包含字母、数字、._~-/，不能包含 ..")
    private String avatarUrl;
}
