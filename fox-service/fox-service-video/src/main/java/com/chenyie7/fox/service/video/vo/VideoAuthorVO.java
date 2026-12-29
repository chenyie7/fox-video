package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 视频作者信息。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "视频作者信息")
@Getter
@Setter
@ToString
public class VideoAuthorVO {

    @Schema(description = "作者用户 ID", example = "10002", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long userId;

    @Schema(description = "作者昵称，用户不存在时降级为「用户已注销」", example = "小狐狸", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;

    @Schema(description = "作者头像展示地址，由 base-url 拼接头像相对路径；无头像、路径非法或用户已注销时为空串",
            example = "https://cdn.example.com/static/avatar/default.png", requiredMode = Schema.RequiredMode.REQUIRED)
    private String avatarUrl;
}
