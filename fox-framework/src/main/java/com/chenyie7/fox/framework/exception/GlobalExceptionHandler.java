package com.chenyie7.fox.framework.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import com.chenyie7.fox.common.exception.BizException;
import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.exception.ErrorCode;
import com.chenyie7.fox.common.result.Result;
import com.chenyie7.fox.framework.i18n.ErrorMessageResolver;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理。所有异常统一转换为 {@link Result} 返回。
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ErrorMessageResolver errorMessageResolver;

    /**
     * 业务异常，按错误码解析当前请求语言文案。
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException e) {
        ErrorCode errorCode = e.getErrorCode();
        String message = errorCode == null
                ? errorMessageResolver.resolve(e.getCode(), e.getMessage())
                : errorMessageResolver.resolve(errorCode, e.getArgs());
        return Result.fail(e.getCode(), message);
    }

    /**
     * 请求体校验失败（@RequestBody + @Valid）。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValid(MethodArgumentNotValidException e) {
        log.warn("请求体参数校验失败: {}", describeBindingErrors(e.getBindingResult()));
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 表单/查询参数绑定校验失败。
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        log.warn("请求参数绑定校验失败: {}", describeBindingErrors(e.getBindingResult()));
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 方法参数校验失败（@RequestParam / @PathVariable + 约束注解）。
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public Result<Void> handleHandlerMethodValidation(HandlerMethodValidationException e) {
        log.warn("方法参数校验失败: {}", describeMethodValidationErrors(e));
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 单参数约束校验失败。
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException e) {
        log.warn("约束校验失败: {}", describeConstraintViolations(e));
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 缺少必填请求参数。
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingParameter(MissingServletRequestParameterException e) {
        log.warn("缺少必填请求参数: {}", e.getParameterName());
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 请求参数类型不匹配。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        Class<?> requiredType = e.getRequiredType();
        log.warn("请求参数类型不匹配: {}，期望类型: {}", e.getName(),
                requiredType == null ? "未知" : requiredType.getSimpleName());
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 请求体无法解析（JSON 格式错误等）。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return fail(CommonErrorCodeEnum.BAD_REQUEST);
    }

    /**
     * 请求方法不支持。
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return fail(CommonErrorCodeEnum.METHOD_NOT_ALLOWED);
    }

    /**
     * 接口或资源不存在。
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public Result<Void> handleNotFound(Exception e) {
        return fail(CommonErrorCodeEnum.NOT_FOUND);
    }

    /**
     * 数据库约束冲突（唯一键冲突等）。
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public Result<Void> handleDataIntegrityViolation(DataIntegrityViolationException e) {
        log.warn("数据约束冲突: {}", e.getMostSpecificCause().getMessage());
        return fail(CommonErrorCodeEnum.CONFLICT);
    }

    /**
     * 未登录。
     */
    @ExceptionHandler(NotLoginException.class)
    public Result<Void> handleNotLogin(NotLoginException e) {
        return fail(CommonErrorCodeEnum.UNAUTHORIZED);
    }

    /**
     * 无角色。
     */
    @ExceptionHandler(NotRoleException.class)
    public Result<Void> handleNotRole(NotRoleException e) {
        return fail(CommonErrorCodeEnum.FORBIDDEN);
    }

    /**
     * 无权限。
     */
    @ExceptionHandler(NotPermissionException.class)
    public Result<Void> handleNotPermission(NotPermissionException e) {
        return fail(CommonErrorCodeEnum.FORBIDDEN);
    }

    /**
     * 兜底异常，不向客户端暴露内部细节。
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("未捕获异常", e);
        return fail(CommonErrorCodeEnum.INTERNAL_ERROR);
    }

    private Result<Void> fail(ErrorCode errorCode) {
        return Result.fail(errorCode.getCode(), errorMessageResolver.resolve(errorCode));
    }

    private static String describeBindingErrors(Errors errors) {
        List<String> details = new ArrayList<>();
        for (ObjectError error : errors.getAllErrors()) {
            String field = error instanceof FieldError
                    ? ((FieldError) error).getField() : error.getObjectName();
            details.add(field + ":" + error.getCode());
        }
        return details.toString();
    }

    private static String describeMethodValidationErrors(HandlerMethodValidationException e) {
        List<String> details = new ArrayList<>();
        for (ParameterValidationResult result : e.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                String[] codes = error.getCodes();
                String code = codes == null || codes.length == 0 ? "invalid" : codes[0];
                details.add(name + ":" + code);
            }
        }
        return details.toString();
    }

    private static String describeConstraintViolations(ConstraintViolationException e) {
        List<String> details = new ArrayList<>();
        for (ConstraintViolation<?> violation : e.getConstraintViolations()) {
            String code = violation.getConstraintDescriptor().getAnnotation()
                    .annotationType().getSimpleName();
            details.add(violation.getPropertyPath() + ":" + code);
        }
        return details.toString();
    }
}
