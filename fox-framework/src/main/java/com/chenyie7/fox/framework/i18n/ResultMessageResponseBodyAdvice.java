package com.chenyie7.fox.framework.i18n;

import com.chenyie7.fox.common.exception.CommonErrorCodeEnum;
import com.chenyie7.fox.common.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 统一返回体成功提示的国际化处理：成功响应（{@code 00000}）的 message 按当前请求语言解析。
 * <p>
 * 错误响应的 message 已由 {@code GlobalExceptionHandler} 解析，此处不再重复处理。
 *
 * @author chenyie7
 * @since 2026-12-31
 */
@RestControllerAdvice
@RequiredArgsConstructor
public class ResultMessageResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    /**
     * 错误消息解析器
     */
    private final ErrorMessageResolver errorMessageResolver;

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return Result.class.isAssignableFrom(returnType.getParameterType());
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (!(body instanceof Result)) {
            return body;
        }
        Result<?> result = (Result<?>) body;
        if (!CommonErrorCodeEnum.SUCCESS.getCode().equals(result.getCode())) {
            return body;
        }
        String message = errorMessageResolver.resolve(CommonErrorCodeEnum.SUCCESS);
        return Result.of(result.getCode(), message, result.getData());
    }
}
