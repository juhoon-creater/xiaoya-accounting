package com.xiaoya.ai.exception;

/**
 * 表示 AI 服务调用其他内部服务时发生错误。
 */
public class InternalServiceException extends RuntimeException {

    public InternalServiceException(
            String message,
            Throwable cause) {
        super(message, cause);
    }

    public InternalServiceException(String message) {
        super(message);
    }
}