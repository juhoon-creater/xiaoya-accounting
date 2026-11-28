package com.xiaoya.accounting.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 表示内部服务调用时身份校验失败。
 */
@Getter
public class InternalAccessException extends RuntimeException {

    /** HTTP 状态。 */
    private final HttpStatus status;

    /** 接口文档规定的错误码。 */
    private final String errorCode;

    private InternalAccessException(
            String message,
            HttpStatus status,
            String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    /**
     * 内部服务令牌无效。
     */
    public static InternalAccessException forbidden() {
        return new InternalAccessException(
                "无权访问内部接口",
                HttpStatus.FORBIDDEN,
                "FORBIDDEN"
        );
    }

    /**
     * 用户身份请求头无效。
     */
    public static InternalAccessException unauthorized() {
        return new InternalAccessException(
                "用户身份无效",
                HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED"
        );
    }
}