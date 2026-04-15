package com.teach.teach.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统操作日志实体类
 */
@Data
@TableName(value = "operation_log", autoResultMap = true)
public class OperationLog {

    /**
     * 日志ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 请求跟踪ID
     */
    private String traceId;

    /**
     * 操作用户ID
     */
    private Long userId;

    /**
     * 操作类型
     */
    private String operationType;

    /**
     * 操作目标
     */
    private String operationTarget;

    /**
     * 操作详情
     */
    private String operationDetail;

    /**
     * HTTP请求方法
     */
    private String requestMethod;

    /**
     * 请求URL
     */
    private String requestUrl;

    /**
     * 请求参数 (JSON)
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private String requestParams;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 响应状态码
     */
    private Integer statusCode;

    /**
     * 响应时间(毫秒)
     */
    private Integer responseTime;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
