package com.teach.teach.exception;

import com.teach.teach.common.RC;
import lombok.Getter;

/**
 * 业务异常类
 */
@Getter
public class BusinessException extends RuntimeException {
    private final Integer code;

    /**
     * 根据消息创建异常
     */
    public BusinessException(String message) {
        super(message);
        this.code = RC.ERROR.getCode();
    }

    /**
     * 根据状态码和消息创建异常
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 根据错误码枚举创建异常
     */
    public BusinessException(RC rc) {
        super(rc.getMessage());
        this.code = rc.getCode();
    }

    /**
     * 根据消息和原因创建异常
     */
    public BusinessException(String message, Throwable cause) {
        super(message, cause);
        this.code = RC.ERROR.getCode();
    }

}
