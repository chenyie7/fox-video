package com.chenyie7.fox.service.interaction.enums;

/**
 * 收藏目标类型。API 直接使用枚举，数据库使用 smallint 编码。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum FavoriteTargetTypeEnum {

    /**
     * 视频
     */
    VIDEO(1);

    private final int code;

    FavoriteTargetTypeEnum(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }


    /**
     * 按数据库编码解析目标类型，未知或为空时返回 null。
     */
    public static FavoriteTargetTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (FavoriteTargetTypeEnum type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
