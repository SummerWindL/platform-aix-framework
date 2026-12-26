package com.platform.aix.controller.pikai.common.exception;

import com.platform.aix.controller.pikai.common.ApiResponse;
import com.platform.aix.controller.pikai.common.enums.ResponseCode;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.util.ContentCachingRequestWrapper;

import javax.servlet.http.HttpServletRequest;
import java.util.stream.Collectors;

/**
 * 全局异常处理类
 * @author fuyanliang
 * @version V1.0.0
 * @date 2025年04月17日 19:20
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    /**
     * 处理业务异常
     * @return
     */
    @ExceptionHandler(BusinessException.class)
    public ApiResponse<?> handleBusinessException(BusinessException ex, HttpServletRequest httpRequest) {
        log.warn("业务异常 - URI: {} | code: {} | {}", httpRequest.getRequestURI(), ex.getRcode(), ex.getMessage());
        return ApiResponse.error(ex.getRcode(), ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ApiResponse<?> handleUnreadable(HttpServletRequest httpRequest, HttpMessageNotReadableException ex) {
        log.warn("请求体无法解析 - URI: {}", httpRequest.getRequestURI());
        return ApiResponse.fail(ResponseCode.BAD_REQUEST, "请求体格式错误");
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ApiResponse<?> handleBadParameter(HttpServletRequest httpRequest, Exception ex) {
        log.warn("请求参数错误 - URI: {} | {}", httpRequest.getRequestURI(), ex.getClass().getSimpleName());
        return ApiResponse.fail(ResponseCode.BAD_REQUEST, "请求参数格式错误");
    }

    @ExceptionHandler(Exception.class)
    public ApiResponse<?> handleUnexpected(HttpServletRequest httpRequest, Exception ex) {
        log.error("未处理异常 - URI: {}", httpRequest.getRequestURI(), ex);
        return ApiResponse.error(500, "系统繁忙");
    }

    /**
     * 处理参数校验异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ApiResponse<?> handleValidationException(MethodArgumentNotValidException ex) {
        String errorMsg = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return ApiResponse.fail(ResponseCode.BAD_REQUEST, errorMsg);
    }
}
