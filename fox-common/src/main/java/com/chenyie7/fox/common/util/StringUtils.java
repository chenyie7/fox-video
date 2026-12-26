package com.chenyie7.fox.common.util;

/**
 * 字符串工具。
 *
 * @author chenyie7
 * @since 2026-12-25
 */
public final class StringUtils {

    private StringUtils() {
    }

    /**
     * 去掉首尾空白，空白字符串返回 null。
     */
    public static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
