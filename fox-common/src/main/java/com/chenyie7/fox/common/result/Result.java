package com.chenyie7.fox.common.result;

import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一返回结果。
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Schema(description = "统一返回结果")
public class Result<T> {

    /**
     * 业务状态码，00000 表示成功
     */
    @Schema(description = "业务状态码，00000 表示成功，其余为业务错误码（见各接口说明）", example = "00000",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private final String code;

    /**
     * 提示信息
     */
    @Schema(description = "提示信息，失败时为错误描述", example = "成功", requiredMode = Schema.RequiredMode.REQUIRED)
    private final String message;

    /**
     * 返回数据
     */
    @Schema(description = "返回数据，失败时为 null；无返回数据的接口为 null")
    private final T data;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(CommonErrorCodeEnum.SUCCESS.getCode(), CommonErrorCodeEnum.SUCCESS.getMessage(), data);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getMessage());
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return fail(errorCode.getCode(), message);
    }

    public static <T> Result<T> fail(String code, String message) {
        return new Result<>(code, message, null);
    }

    public static <T> Result<T> of(String code, String message, T data) {
        return new Result<>(code, message, data);
    }
}
