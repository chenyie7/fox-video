package com.chenyie7.fox.service.interaction.enums;

/**
 * 收藏夹可见性。API 使用枚举名，数据库使用 smallint 编码。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum FavoriteVisibilityEnum {

    /**
     * 公开
     */
    PUBLIC(1),

    /**
     * 私密
     */
    PRIVATE(2);

    private final int code;

    FavoriteVisibilityEnum(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 按数据库编码解析可见性，未知或为空时返回 null。
     */
    public static FavoriteVisibilityEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (FavoriteVisibilityEnum visibility : values()) {
            if (visibility.code == code) {
                return visibility;
            }
        }
        return null;
    }
}
