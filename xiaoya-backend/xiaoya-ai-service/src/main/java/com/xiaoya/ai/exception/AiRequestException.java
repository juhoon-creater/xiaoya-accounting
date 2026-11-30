package com.xiaoya.ai.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 表示 AI 文件上传或识别请求不符合接口要求。
 */
@Getter
public class AiRequestException extends RuntimeException {

    /** 返回给客户端的 HTTP 状态。 */
    private final HttpStatus status;

    /** 接口文档规定的稳定错误码。 */
    private final String errorCode;

    private AiRequestException(
            String message,
            HttpStatus status,
            String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    /**
     * 请求参数缺失或不合法。
     */
    public static AiRequestException invalidParameter(
            String message) {
        return new AiRequestException(
                message,
                HttpStatus.BAD_REQUEST,
                "INVALID_PARAMETER"
        );
    }

    /**
     * 上传文件超过接口限制。
     */
    public static AiRequestException fileTooLarge() {
        return new AiRequestException(
                "上传文件不能超过10MB",
                HttpStatus.PAYLOAD_TOO_LARGE,
                "FILE_TOO_LARGE"
        );
    }

    /**
     * 上传的文件类型不受支持。
     */
    public static AiRequestException fileTypeNotSupported() {
        return new AiRequestException(
                "仅支持MP3、M4A、WAV或AAC音频",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "FILE_TYPE_NOT_SUPPORTED"
        );
    }

    /**
     * 音频内容无法识别为有效语音。
     */
    public static AiRequestException speechNotRecognized() {
        return new AiRequestException(
                "无法识别音频中的语音",
                HttpStatus.UNPROCESSABLE_ENTITY,
                "SPEECH_NOT_RECOGNIZED"
        );
    }
    /**
     * 上传的小票图片类型不受支持。
     */
    public static AiRequestException imageTypeNotSupported() {
        return new AiRequestException(
                "仅支持JPG、PNG或WebP图片",
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "FILE_TYPE_NOT_SUPPORTED"
        );
    }
    /**
     * requestId已经被另一个聊天请求使用。
     */
    public static AiRequestException requestIdConflict() {
        return new AiRequestException(
                "requestId已被其他聊天请求使用，请生成新的requestId",
                HttpStatus.CONFLICT,
                "REQUEST_ID_CONFLICT"
        );
    }
}