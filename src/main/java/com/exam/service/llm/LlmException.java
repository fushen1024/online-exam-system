package com.exam.service.llm;

/**
 * 大模型调用异常基类。
 * <p>
 * 失败类型决定重试策略（docs/07 6.3）：
 * <ul>
 *   <li>{@code TIMEOUT} / {@code NETWORK} / {@code SERVER}：重试 N 次，退避 2s → 4s</li>
 *   <li>{@code RATE_LIMIT}：重试 N 次，退避 5s → 10s</li>
 *   <li>{@code PARSE} / {@code INVALID_SCORE}：重试 1 次，退避 1s</li>
 *   <li>{@code AUTH} / {@code INSUFFICIENT_BALANCE} / {@code BAD_REQUEST}：不重试</li>
 * </ul>
 */
public class LlmException extends Exception {

    private static final long serialVersionUID = 1L;

    /** 失败类型 */
    public enum Type {
        /** 401 鉴权失败 */
        AUTH,
        /** 400 模型名无效等请求错误 */
        BAD_REQUEST,
        /** 429 限流 */
        RATE_LIMIT,
        /** 读取超时 */
        TIMEOUT,
        /** 网络不可达 */
        NETWORK,
        /** 5xx 服务端错误 */
        SERVER,
        /** 账户余额不足 */
        INSUFFICIENT_BALANCE,
        /** 返回内容解析失败 */
        PARSE,
        /** 模型返回分数越界 */
        INVALID_SCORE,
        /** 其他 */
        UNKNOWN
    }

    private final Type type;

    public LlmException(Type type, String message) {
        super(message);
        this.type = type;
    }

    public LlmException(Type type, String message, Throwable cause) {
        super(message, cause);
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    /** 该失败类型是否允许重试 */
    public boolean isRetryable() {
        return type == Type.TIMEOUT || type == Type.NETWORK || type == Type.SERVER
                || type == Type.RATE_LIMIT || type == Type.PARSE || type == Type.INVALID_SCORE;
    }
}
