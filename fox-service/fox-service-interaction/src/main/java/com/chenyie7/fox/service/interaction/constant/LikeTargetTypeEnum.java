package com.chenyie7.fox.service.interaction.constant;

/**
 * 点赞目标类型。库内保存 {@link #getCode()} 编码，对外使用枚举名。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum LikeTargetTypeEnum {

    /**
     * 视频
     */
    VIDEO(1);

    private final int code;

    LikeTargetTypeEnum(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

}
