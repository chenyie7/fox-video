package com.chenyie7.fox.service.video.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 管理端视频作者信息。
 *
 * @author chenyie7
 * @since 2026-12-28
 */
@Schema(description = "管理端视频作者信息")
@Getter
@Setter
@ToString
public class AdminVideoAuthorVO {

    @Schema(description = "作者用户 ID", example = "10002", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long userId;

    @Schema(description = "作者昵称，用户不存在时降级为「用户已注销」", example = "小狐狸", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nickname;
}
