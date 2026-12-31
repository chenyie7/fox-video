package com.chenyie7.fox.framework.i18n;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 测试用错误码：覆盖文案表存在、缺失与带占位符场景。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
public enum TestErrorCodeEnum implements ErrorCode {

    PART_NOT_UPLOADED("T00001", "分片 {0} 尚未上传（兜底）"),

    DEFAULT_MESSAGE("T00002", "无占位默认文案（兜底）"),

    MULTI_ARGS("T00003", "参数 {0} 与 {1}（兜底）"),

    MISSING_KEY("T99999", "枚举兜底文案"),

    MISSING_KEY_WITH_ARG("T99998", "枚举兜底文案 {0}");

    private final String code;

    private final String message;

    TestErrorCodeEnum(String code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}
