package com.chenyie7.fox.service.interaction.exception;

import com.chenyie7.fox.common.exception.ErrorCode;

/**
 * 互动模块投币相关错误码（A141xx）。
 *
 * @author chenyie7
 * @since 2026-12-27
 */
public enum CoinErrorCodeEnum implements ErrorCode {

    /**
     * 目标不存在、类型不支持或暂不可投
     */
    TARGET_NOT_FOUND("A14101", "投币目标不存在或暂不可投"),

    /**
     * 不能给自己投币
     */
    CANNOT_COIN_SELF("A14102", "不能给自己投币"),

    /**
     * 超过同一目标累计投币上限（默认 2 币）
     */
    COIN_LIMIT_EXCEEDED("A14103", "超过该目标累计投币上限"),

    /**
     * 硬币余额不足
     */
    INSUFFICIENT_COIN("A14104", "硬币余额不足"),

    /**
     * 硬币账户不存在
     */
    COIN_ACCOUNT_NOT_FOUND("A14105", "硬币账户不存在");

    private final String code;

    private final String message;

    CoinErrorCodeEnum(String code, String message) {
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
