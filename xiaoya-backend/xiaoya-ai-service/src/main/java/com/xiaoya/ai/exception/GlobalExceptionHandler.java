package com.xiaoya.ai.exception;

import com.xiaoya.ai.common.ApiErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * 将 AI 服务中的异常转换成统一 HTTP 错误响应。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理调用和解析大模型时发生的已知异常。
     *
     * @param exception AI 模型异常
     * @return 接口文档约定的错误状态和响应体
     */
    @ExceptionHandler(AiModelException.class)
    public ResponseEntity<ApiErrorResponse> handleAiModelException(
            AiModelException exception) {

        log.warn(
                "AI模型调用失败，errorCode={}, status={}",
                exception.getErrorCode(),
                exception.getStatus().value()
        );

        return ResponseEntity
                .status(exception.getStatus())
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        exception.getErrorCode()
                ));
    }

    /**
     * 处理未预期的系统异常。
     *
     * @param exception 未预期异常
     * @return 统一的服务内部错误
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception exception) {

        // 完整异常只写入服务端日志，不能返回给前端。
        log.error("AI服务发生未预期异常", exception);

        return ResponseEntity
                .internalServerError()
                .body(ApiErrorResponse.failure(
                        "服务内部错误",
                        "INTERNAL_ERROR"
                ));
    }
    /**
     * 处理请求 DTO 字段校验失败。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(
            MethodArgumentNotValidException exception) {

        var fieldError =
                exception.getBindingResult().getFieldError();

        String message = fieldError == null
                ? "请求参数不合法"
                : fieldError.getDefaultMessage();

        log.warn("AI接口参数校验失败，message={}", message);

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        message,
                        "INVALID_PARAMETER"
                ));
    }

    /**
     * 处理 JSON 格式、日期格式或字段类型错误。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception) {

        log.warn("AI接口请求体无法解析");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        "请求JSON格式或字段类型不正确",
                        "INVALID_PARAMETER"
                ));
    }
    /**
     * 处理调用其他内部服务时发生的异常。
     */
    @ExceptionHandler(InternalServiceException.class)
    public ResponseEntity<ApiErrorResponse> handleInternalServiceException(
            InternalServiceException exception) {

        log.error(
                "AI服务调用内部依赖失败，exceptionType={}",
                exception.getClass().getSimpleName()
        );

        return ResponseEntity
                .internalServerError()
                .body(ApiErrorResponse.failure(
                        "服务内部错误",
                        "INTERNAL_ERROR"
                ));
    }
    /**
     * 处理AI文件上传和识别请求错误。
     */
    @ExceptionHandler(AiRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleAiRequestException(
            AiRequestException exception) {

        log.warn(
                "AI请求校验失败，errorCode={}, status={}",
                exception.getErrorCode(),
                exception.getStatus().value()
        );

        return ResponseEntity
                .status(exception.getStatus())
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        exception.getErrorCode()
                ));
    }
    /**
     * 处理Spring在进入Controller前拦截的超大文件。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorResponse> handleMaxUploadSize(
            MaxUploadSizeExceededException exception) {

        log.warn("AI接口上传文件超过大小限制");

        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiErrorResponse.failure(
                        "上传文件不能超过10MB",
                        "FILE_TOO_LARGE"
                ));
    }
    /**
     * 处理报告不存在或不属于当前用户。
     */
    @ExceptionHandler(AiReportNotFoundException.class)
    public ResponseEntity<ApiErrorResponse>
    handleAiReportNotFoundException(
            AiReportNotFoundException exception) {

        log.warn("AI分析报告不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "AI_REPORT_NOT_FOUND"
                ));
    }
    /**
     * 处理聊天会话不存在或不属于当前用户。
     */
    @ExceptionHandler(AiChatSessionNotFoundException.class)
    public ResponseEntity<ApiErrorResponse>
    handleAiChatSessionNotFoundException(
            AiChatSessionNotFoundException exception) {

        log.warn("AI聊天会话不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "AI_CHAT_SESSION_NOT_FOUND"
                ));
    }
}