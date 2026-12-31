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
    INT(1),

    /**
     * 小数
     */
    DECIMAL(2),

    /**
     * 字符串
     */
    STRING(3),

    /**
     * 布尔
     */
    BOOLEAN(4);

    /**
     * 数据库编码
     */
    private final int code;

    SystemConfigValueTypeEnum(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
