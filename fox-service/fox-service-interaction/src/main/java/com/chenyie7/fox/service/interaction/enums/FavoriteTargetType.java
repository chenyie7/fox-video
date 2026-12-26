package com.chenyie7.fox.service.interaction.enums;

/**
 * 收藏目标类型。API 使用枚举名字符串，数据库使用 smallint 编码。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum FavoriteTargetType {

    /**
     * 视频
     */
    VIDEO(1);

    private final int code;

    FavoriteTargetType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 按枚举名解析目标类型，未知或为空时返回 null。
     */
    public static FavoriteTargetType fromName(String name) {
        if (name == null) {
            return null;
        }
        for (FavoriteTargetType type : values()) {
            if (type.name().equals(name)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 按数据库编码解析目标类型，未知或为空时返回 null。
     */
    public static FavoriteTargetType fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (FavoriteTargetType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
