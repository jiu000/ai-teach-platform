package com.teach.teach.common;

import lombok.Getter;

/**
 * 响应状态码枚举
 */
@Getter
public enum RC {

    // 通用状态码
    SUCCESS(200, "操作成功"),
    ERROR(500, "操作失败"),

    // 参数相关 400-499
    PARAM_ERROR(400, "参数错误"),
    PARAM_IS_BLANK(401, "参数为空"),
    PARAM_TYPE_ERROR(402, "参数类型错误"),
    PARAM_NOT_COMPLETE(403, "参数缺失"),

    // 用户相关 1000-1999
    USER_NOT_LOGIN(1001, "用户未登录"),
    USER_ACCOUNT_EXPIRED(1002, "账号已过期"),
    USER_CREDENTIALS_ERROR(1003, "用户名或密码错误"),
    USER_CREDENTIALS_EXPIRED(1004, "密码过期"),
    USER_ACCOUNT_DISABLE(1005, "账号已被禁用"),
    USER_ACCOUNT_LOCKED(1006, "账号已被锁定"),
    USER_ACCOUNT_NOT_EXIST(1007, "账号不存在"),
    USER_ACCOUNT_ALREADY_EXIST(1008, "账号已存在"),
    USER_ACCOUNT_USE_BY_OTHERS(1009, "账号正在被其他人使用"),
    USER_PENDING_REVIEW(1010, "账号待审核"),

    // 认证相关 2000-2999
    TOKEN_INVALID(2001, "无效的token"),
    TOKEN_EXPIRED(2002, "token已过期"),
    TOKEN_MISSING(2003, "token缺失"),
    PERMISSION_DENIED(2004, "权限不足"),
    UNAUTHORIZED(2005,"无效的认证"),

    // 业务相关 3000-3999
    USERNAME_EXIST(3001, "用户名已存在"),
    EMAIL_EXIST(3002, "邮箱已被注册"),
    PHONE_EXIST(3003, "手机号已被注册"),
    PRODUCT_STOCK_INSUFFICIENT(3004,"商品库存不足"),

    ARTICLE_NOT_FOUND(3101, "文章已消失在星辰大海"),
    ARTICLE_AUTHOR_MISMATCH(3102, "非本人文章，无权修改"),
    ARTICLE_STATUS_INVALID(3103, "当前状态不允许此操作"),

    ORDER_NOT_EXIST(3201,"订单不存在"),

    RESOURCE_NOT_FOUND(3301,"资源不存在"),

    //学科
    SUBJECT_CODE_DUPLICATE(3401,"学科代码已存在"),
    SUBJECT_NOT_EXISTING(3402,"学科不存在"),

    //文章标签
    TAG_LIMIT_EXCEEDED(3501,"文章标签过多，您最多只能选择5个"),
    TAG_NAME_INVALID(3502,"标签不合法"),

    //视频
    VIDEO_NOT_EXISTING(3601,"视频不存在"),

    // 课程相关 3700-3799
    COURSE_NOT_FOUND(3701, "课程不存在"),
    COURSE_CODE_DUPLICATE(3702, "课程代码已存在"),
    COURSE_NOT_OWNER(3703, "非课程负责教师，无权操作"),
    COURSE_ALREADY_PUBLISHED(3704, "课程已发布，无法删除"),
    COURSE_DATE_INVALID(3705, "结课日期不能早于开课日期"),
    COURSE_EPISODE_DUPLICATE(3706, "该视频已在课程中"),
    COURSE_EPISODE_NOT_FOUND(3707, "集数不存在"),
    COURSE_EPISODE_NUMBER_CONFLICT(3708, "集数序号冲突"),

    // 课程选课申请相关 3710-3729
    COURSE_ENROLLMENT_NOT_FOUND(3710, "选课申请不存在"),
    COURSE_ENROLLMENT_DUPLICATE(3711, "您已申请过该课程，请勿重复申请"),
    COURSE_ENROLLMENT_ALREADY_APPROVED(3712, "该申请已通过，无法重复操作"),
    COURSE_ENROLLMENT_ALREADY_REJECTED(3713, "该申请已被拒绝"),
    COURSE_ENROLLMENT_NOT_PENDING(3714, "只能审批待处理的申请"),
    COURSE_ACCESS_DENIED(3715, "您尚未获得该课程的访问权限，请先提交选课申请"),
    COURSE_ENROLLMENT_SELF_REVIEW(3716, "不能审批自己的申请"),

    // 站内信相关 3800-3899
    NOTIFICATION_NOT_FOUND(3801, "站内信不存在"),
    NOTIFICATION_ACCESS_DENIED(3802, "无权访问该站内信"),
    NOTIFICATION_ALREADY_READ(3803, "站内信已读"),
    NOTIFICATION_SEND_FAILED(3804, "站内信发送失败"),

    // AI 会话相关 3900-3999
    AI_CONVERSATION_NOT_FOUND(3901, "会话不存在"),
    AI_CONVERSATION_ACCESS_DENIED(3902, "无权访问该会话"),
    AI_CONVERSATION_TITLE_INVALID(3903, "会话标题不能为空"),

    //验证码相关
    AI_REVIEW_BUSY(4001,"验证码发送频繁"),

    AI_REVIEW_REJECTED(4002, "发布失败，文章包含不合规内容"),
    AI_REVIEW_FAILED(4003, "AI 审核服务暂不可用，请稍后重试"),

    // 题库相关 4100-4199
    EXERCISE_QUESTION_NOT_FOUND(4101, "练习题不存在"),
    EXERCISE_QUESTION_NOT_OWNER(4102, "非题目创建者，无权操作"),
    EXERCISE_QUESTION_OPTIONS_REQUIRED(4103, "选择题必须提供选项"),
    EXERCISE_QUESTION_ANSWER_REQUIRED(4104, "必须提供参考答案"),
    EXERCISE_SUBMISSION_DUPLICATE(4105, "请勿重复提交"),

    // 系统相关 9000-9999
    SYSTEM_ERROR(9000, "系统异常"),
    NETWORK_ERROR(9001, "网络异常"),
    DATABASE_ERROR(9002, "数据库异常"),
    FILE_UPLOAD_ERROR(9003, "文件上传失败");

    private final Integer code;
    private final String message;

    RC(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}

