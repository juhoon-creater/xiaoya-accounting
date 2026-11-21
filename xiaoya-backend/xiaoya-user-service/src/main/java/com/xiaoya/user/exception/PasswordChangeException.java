package com.xiaoya.user.exception;

import lombok.Getter;

/**
 * 修改密码过程中可预期的业务异常。
 */
@Getter
public class PasswordChangeException extends RuntimeException {

    private final Reason reason;

    public PasswordChangeException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public enum Reason {
        CURRENT_PASSWORD_INCORRECT,
        SAME_AS_CURRENT
    }
}