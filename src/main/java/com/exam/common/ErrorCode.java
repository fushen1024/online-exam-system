package com.exam.common;

/**
 * 业务错误码（HTTP 状态码统一 200，见 docs/03-接口设计.md 1.2）。
 */
public final class ErrorCode {

    private ErrorCode() {
    }

    /** 成功 */
    public static final int OK = 0;
    /** 参数校验失败 */
    public static final int BAD_REQUEST = 400;
    /** 未登录或 Session 过期 */
    public static final int UNAUTHORIZED = 401;
    /** 无权限（角色不符或跨教师访问） */
    public static final int FORBIDDEN = 403;
    /** 资源不存在 */
    public static final int NOT_FOUND = 404;
    /** 业务状态冲突（如已交卷、题量不足） */
    public static final int CONFLICT = 409;
    /** 频率限制（登录失败过多） */
    public static final int TOO_MANY_REQUESTS = 429;
    /** 服务端异常 */
    public static final int SERVER_ERROR = 500;
}
