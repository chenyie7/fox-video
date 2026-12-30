package com.chenyie7.fox.service.interaction.enums;

/**
 * 点赞目标类型。API 直接使用枚举，数据库使用 smallint 编码。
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
