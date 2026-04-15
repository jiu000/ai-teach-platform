package com.teach.teach.exception;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Objects;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 处理自定义业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
        return R.error(e.getCode(), e.getMessage());
    }

    /**
     * 处理 Spring Security 认证异常 (如: 登录失败)
     */
    @ExceptionHandler(BadCredentialsException.class)
    public R<Void> handleBadCredentialsException(BadCredentialsException e) {
        log.warn("认证失败: {}", e.getMessage());
        return R.error(RC.USER_CREDENTIALS_ERROR);
    }

    /**
     * 处理 Spring Security 权限不足异常
     */
    @ExceptionHandler(AccessDeniedException.class)
    public R<Void> handleAccessDeniedException(AccessDeniedException e) {
        log.warn("权限不足: {}", e.getMessage());
        return R.accessDenied(); // 稍后在 R 类中补充此便捷方法，或直接使用 RC
    }

    /**
     * 处理通用认证异常
     */
    @ExceptionHandler(AuthenticationException.class)
    public R<Void> handleAuthenticationException(AuthenticationException e) {
        log.warn("认证异常: {}", e.getMessage());
        return R.error(RC.USER_NOT_LOGIN);
    }

    /**
     * 处理参数校验异常 (JSON Body)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = Objects.requireNonNull(e.getBindingResult().getFieldError()).getDefaultMessage();
        log.warn("参数校验异常(Body): {}", message);
        return R.error(RC.PARAM_ERROR.getCode(), message);
    }

    /**
     * 处理参数校验异常 (Form Data / URL Params)
     */
    @ExceptionHandler(BindException.class)
    public R<Void> handleBindException(BindException e) {
        String message = Objects.requireNonNull(e.getBindingResult().getFieldError()).getDefaultMessage();
        log.warn("参数绑定异常: {}", message);
        return R.error(RC.PARAM_ERROR.getCode(), message);
    }

    /**
     * 处理 JSON 解析异常
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public R<Void> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.warn("JSON解析异常: {}", e.getMessage());
        String message = "请求参数格式错误，请检查请求体是否为JSON格式";
        
        // 提供更具体的错误信息
        if (e.getMessage() != null) {
            if (e.getMessage().contains("Cannot construct instance")) {
                message = "JSON反序列化失败，请检查请求体格式是否正确";
            } else if (e.getMessage().contains("Cannot deserialize value of type")) {
                // 提取字段名和错误值
                if (e.getMessage().contains("subjectId")) {
                    message = "subjectId 字段格式错误：应为数字类型，不能为字符串";
                } else if (e.getMessage().contains("java.lang.Long")) {
                    message = "请求参数类型错误：Long类型字段必须为数字，不能为字符串";
                } else {
                    message = "请求参数类型错误，请检查字段类型是否匹配";
                }
            }
        }
        
        return R.error(RC.PARAM_ERROR.getCode(), message);
    }

    /**
     * 处理其他所有不可知异常
     */
    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception e) {
        log.error("系统不可预知异常: ", e);
        return R.error(RC.SYSTEM_ERROR);
    }
}
