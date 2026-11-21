package com.xiaoya.user.exception;

import com.xiaoya.user.common.ApiErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * 集中处理用户服务 Controller 抛出的异常，
 * 避免每个接口重复编写错误响应逻辑。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 @Valid 触发的请求字段校验错误。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException exception) {

        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("请求参数不合法");

        log.warn("用户请求字段校验失败，message={}", message);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        message,
                        "INVALID_PARAMETER"
                ));
    }

    /**
     * 处理注册时用户名已存在的异常。
     */
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<ApiErrorResponse> handleUsernameAlreadyExists(
            UsernameAlreadyExistsException exception) {

        log.warn("用户注册失败：用户名已存在");

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "USERNAME_ALREADY_EXISTS"
                ));
    }

    /**
     * 处理用户名或密码错误的登录异常。
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCredentials(
            InvalidCredentialsException exception) {

        log.warn("用户登录失败：用户名或密码错误");

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "INVALID_CREDENTIALS"
                ));
    }

    /**
     * 处理当前登录身份对应的用户记录不存在。
     */
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleUserNotFound(
            UserNotFoundException exception) {

        log.warn("用户操作失败：Token对应的用户记录不存在");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "RESOURCE_NOT_FOUND"
                ));
    }

    /**
     * 处理头像存储服务主动抛出的业务异常。
     */
    @ExceptionHandler(AvatarUploadException.class)
    public ResponseEntity<ApiErrorResponse> handleAvatarUpload(
            AvatarUploadException exception) {

        HttpStatus status;
        String errorCode;

        switch (exception.getReason()) {
            case EMPTY_FILE -> {
                status = HttpStatus.BAD_REQUEST;
                errorCode = "INVALID_PARAMETER";
            }
            case FILE_TOO_LARGE -> {
                status = HttpStatus.PAYLOAD_TOO_LARGE;
                errorCode = "FILE_TOO_LARGE";
            }
            case UNSUPPORTED_TYPE -> {
                status = HttpStatus.UNSUPPORTED_MEDIA_TYPE;
                errorCode = "FILE_TYPE_NOT_SUPPORTED";
            }
            case STORAGE_FAILURE -> {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
                errorCode = "INTERNAL_ERROR";
            }
            default -> {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
                errorCode = "INTERNAL_ERROR";
            }
        }

        log.warn("头像上传失败，reason={}", exception.getReason());

        return ResponseEntity
                .status(status)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        errorCode
                ));
    }

    /**
     * 处理 Spring 在进入 Controller 前拦截的超大文件。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException exception) {

        log.warn("头像上传失败：请求文件超过5MB");

        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiErrorResponse.failure(
                        "头像文件不能超过5MB",
                        "FILE_TOO_LARGE"
                ));
    }

    /**
     * 处理 multipart 请求中缺少 file 字段。
     */
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingRequestPart(
            MissingServletRequestPartException exception) {

        log.warn("文件上传请求缺少必要字段，partName={}",
                exception.getRequestPartName());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        "请选择需要上传的文件",
                        "INVALID_PARAMETER"
                ));
    }

    /**
     * 处理格式不完整或无法解析的 multipart 请求。
     */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiErrorResponse> handleMultipartException(
            MultipartException exception) {

        // 不记录文件内容，只记录异常类型。
        log.warn("文件上传请求格式无效，exceptionType={}",
                exception.getClass().getSimpleName());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        "请选择需要上传的文件",
                        "INVALID_PARAMETER"
                ));
    }

    /**
     * 处理头像上传请求未使用 multipart/form-data。
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception) {

        // 只记录请求媒体类型，不记录上传内容。
        log.warn("文件上传请求类型不支持，contentType={}",
                exception.getContentType());

        return ResponseEntity
                .status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ApiErrorResponse.failure(
                        "头像上传必须选择文件并使用multipart/form-data",
                        "FILE_TYPE_NOT_SUPPORTED"
                ));
    }

    /**
     * 处理修改密码时的业务校验错误。
     */
    @ExceptionHandler(PasswordChangeException.class)
    public ResponseEntity<ApiErrorResponse> handlePasswordChange(
            PasswordChangeException exception) {

        String errorCode =
                exception.getReason()
                        == PasswordChangeException.Reason
                        .CURRENT_PASSWORD_INCORRECT
                        ? "CURRENT_PASSWORD_INCORRECT"
                        : "INVALID_PARAMETER";

        log.warn("修改密码请求失败，reason={}",
                exception.getReason());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        errorCode
                ));
    }

    /**
     * 处理其他未预期异常，避免把堆栈和敏感信息返回给客户端。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception exception) {

        // 完整异常只记录在服务端日志中。
        log.error("用户服务发生未预期异常", exception);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiErrorResponse.failure(
                        "服务内部错误",
                        "INTERNAL_ERROR"
                ));
    }
}