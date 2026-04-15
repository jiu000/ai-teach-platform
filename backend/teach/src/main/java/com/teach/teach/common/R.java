package com.teach.teach.common;

//传递状态码
import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果类
 * @param <T> 响应数据类型
 */
@Data
public class R<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 响应状态码
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 时间戳
     */
    private Long timestamp;

    public R() {
        this.timestamp = System.currentTimeMillis();
    }

    public R(Integer code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    /**
     * 成功响应（无数据）
     */
    public static <T> R<T> success() {
        return new R<>(RC.SUCCESS.getCode(), RC.SUCCESS.getMessage(), null);
    }

    /**
     * 成功响应（带数据）
     */
    public static <T> R<T> success(T data) {
        return new R<>(RC.SUCCESS.getCode(), RC.SUCCESS.getMessage(), data);
    }

    /**
     * 成功响应（自定义消息）
     */
    public static <T> R<T> success(String message, T data) {
        return new R<>(RC.SUCCESS.getCode(), message, data);
    }

    /**
     * 失败响应（使用默认失败消息）
     */
    public static <T> R<T> error() {
        return new R<>(RC.ERROR.getCode(), RC.ERROR.getMessage(), null);
    }

    /**
     * 失败响应（自定义消息）
     */
    public static <T> R<T> error(String message) {
        return new R<>(RC.ERROR.getCode(), message, null);
    }

    /**
     * 失败响应（自定义状态码和消息）
     */
    public static <T> R<T> error(Integer code, String message) {
        return new R<>(code, message, null);
    }

    /**
     * 失败响应（使用 RC 枚举）
     */
    public static <T> R<T> error(RC resultCode) {
        return new R<>(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /**
     * 权限不足响应
     */
    public static <T> R<T> accessDenied() {
        return new R<>(RC.PERMISSION_DENIED.getCode(), RC.PERMISSION_DENIED.getMessage(), null);
    }

    /**
     * 自定义响应
     */
    public static <T> R<T> build(Integer code, String message, T data) {
        return new R<>(code, message, data);
    }

    /**
     * 判断是否成功
     */
    public boolean isSuccess() {
        return RC.SUCCESS.getCode().equals(this.code);
    }
}

