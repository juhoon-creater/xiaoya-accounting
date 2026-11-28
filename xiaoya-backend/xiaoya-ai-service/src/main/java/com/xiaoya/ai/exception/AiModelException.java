package com.xiaoya.ai.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 表示调用或解析大模型时发生的可识别异常。
 */
@Getter
public class AiModelException extends RuntimeException {

    /** 接口需要返回的 HTTP 状态。 */
    private final HttpStatus status;

    /** 接口文档约定的稳定错误码。 */
    private final String errorCode;

    private AiModelException(
            String message,
            HttpStatus status,
            String errorCode,
            Throwable cause) {
        super(message, cause);
        this.status = status;
        this.errorCode = errorCode;
    }

    /**
     * 模型返回的内容无法解析或缺少必要字段。
     */
    public static AiModelException responseInvalid(String message) {
        return new AiModelException(
                message,
                HttpStatus.UNPROCESSABLE_ENTITY,
                "AI_RESPONSE_INVALID",
                null
        );
    }

    /**
     * 模型平台限制了当前调用频率。
     */
    public static AiModelException requestLimited() {
        return new AiModelException(
                "AI调用过于频繁，请稍后重试",
                HttpStatus.TOO_MANY_REQUESTS,
                "AI_REQUEST_LIMITED",
                null
        );
    }

    /**
     * 模型平台暂时无法访问。
     */
    public static AiModelException serviceUnavailable(Throwable cause) {
        return new AiModelException(
                "AI服务暂时不可用，请稍后重试",
                HttpStatus.SERVICE_UNAVAILABLE,
                "AI_SERVICE_UNAVAILABLE",
                cause
        );
    }
}