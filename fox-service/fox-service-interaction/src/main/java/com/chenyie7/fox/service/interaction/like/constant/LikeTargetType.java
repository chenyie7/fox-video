package com.chenyie7.fox.service.interaction.like.constant;

import java.util.Locale;

/**
 * 点赞目标类型。库内保存 {@link #getCode()} 编码，对外使用枚举名。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum LikeTargetType {

    /**
     * 视频
     */
    VIDEO(1);

    private final int code;

    LikeTargetType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    /**
     * 按外部名称解析目标类型，忽略首尾空白与大小写；不支持时返回 null。
     */
    public static LikeTargetType fromName(String name) {
        if (name == null) {
            return null;
        }
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            return null;
        }
        for (LikeTargetType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        return null;
    }
}
