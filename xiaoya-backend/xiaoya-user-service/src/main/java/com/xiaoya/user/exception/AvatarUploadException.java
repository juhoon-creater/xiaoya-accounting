package com.xiaoya.user.exception;

import lombok.Getter;

/**
 * 头像上传过程中发生的可识别业务异常。
 */
@Getter
public class AvatarUploadException extends RuntimeException {

    /** 头像上传失败的具体原因。 */
    private final Reason reason;

    public AvatarUploadException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public AvatarUploadException(
            Reason reason,
            String message,
            Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    /**
     * 不同原因将在全局异常处理中转换成对应的 HTTP 状态码。
     */
    public enum Reason {
        EMPTY_FILE,
        FILE_TOO_LARGE,
        UNSUPPORTED_TYPE,
        STORAGE_FAILURE
    }
}