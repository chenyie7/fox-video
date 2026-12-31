package com.chenyie7.fox.service.config.enums;

/**
 * 系统配置值类型。数据库 value_type 使用 smallint 编码。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
public enum SystemConfigValueTypeEnum {

    /**
     * 整数
     */
    INT(1, "整数"),

    /**
     * 小数
     */
    DECIMAL(2, "小数"),

    /**
     * 字符串
     */
    STRING(3, "字符串"),

    /**
     * 布尔
     */
    BOOLEAN(4, "布尔");

    private final int code;

    private final String description;

    SystemConfigValueTypeEnum(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public int getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 按数据库编码解析值类型，未知或为空时返回 null。
     */
    public static SystemConfigValueTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (SystemConfigValueTypeEnum type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return null;
    }
}
