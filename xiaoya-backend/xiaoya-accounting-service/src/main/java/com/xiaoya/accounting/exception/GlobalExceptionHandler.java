package com.xiaoya.accounting.exception;

import com.xiaoya.accounting.common.ApiErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.validation.BindException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;


/**
 * 集中处理记账服务的异常，并转换为统一 HTTP 错误响应。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 将非法参数异常转换为接口文档约定的 400 响应。
     */
    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidParameter(
            InvalidParameterException exception) {
        ApiErrorResponse body = ApiErrorResponse.failure(
                exception.getMessage(),
                "INVALID_PARAMETER"
        );
        log.warn("业务参数校验失败: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
    /**
     * 将请求 DTO 的字段校验错误转换为统一的 400 响应。
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            BindException exception) {
        // 取第一个字段的校验提示；没有具体字段错误时使用通用提示。
        var fieldError = exception.getFieldError();
        String message = (fieldError == null)
                ? "请求参数不合法"
                : fieldError.getDefaultMessage();

        ApiErrorResponse body = ApiErrorResponse.failure(
                message,
                "INVALID_PARAMETER"
        );
        log.warn("请求字段校验失败: {}", message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
    /**
     * 将 JSON 格式或字段类型转换错误转换为统一的 400 响应。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception) {

        ApiErrorResponse body = ApiErrorResponse.failure(
                "请求 JSON 格式或字段类型不正确",
                "INVALID_PARAMETER"
        );
        log.warn("请求 JSON 解析失败");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
    /**
     * 处理未预期异常，只向调用方返回通用错误信息。
     */
    /**
     * 处理当前用户无法访问的账单详情。
     */
    @ExceptionHandler(BillNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleBillNotFound(
            BillNotFoundException exception) {

        log.warn("账单详情不存在或不属于当前用户");

        ApiErrorResponse body = ApiErrorResponse.failure(
                exception.getMessage(),
                "BILL_NOT_FOUND"
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(body);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception exception) {

        // 详细异常只留在服务端日志中，不返回给 App。
        log.error("记账服务发生未预期异常", exception);

        ApiErrorResponse body = ApiErrorResponse.failure(
                "服务内部错误",
                "INTERNAL_ERROR"
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(body);
    }
    /**
     * 处理自定义分类名称冲突。
     */
    @ExceptionHandler(CategoryNameConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleCategoryNameConflict(
            CategoryNameConflictException exception) {

        log.warn("自定义分类操作失败：分类名称冲突");

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "CATEGORY_NAME_CONFLICT"
                ));
    }
    /**
     * 处理分类不存在或无权访问。
     */
    @ExceptionHandler(CategoryNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleCategoryNotFound(
            CategoryNotFoundException exception) {

        log.warn("分类操作失败：分类不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "CATEGORY_NOT_FOUND"
                ));
    }

    /**
     * 处理已使用分类修改收支类型的冲突。
     */
    @ExceptionHandler(CategoryTypeInUseException.class)
    public ResponseEntity<ApiErrorResponse> handleCategoryTypeInUse(
            CategoryTypeInUseException exception) {

        log.warn("分类操作失败：已使用分类不能修改类型");

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "CATEGORY_TYPE_IN_USE"
                ));
    }
    /**
     * 处理账单分类无效或无权使用。
     */
    @ExceptionHandler(InvalidCategoryException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidCategory(
            InvalidCategoryException exception) {

        log.warn("账单操作失败：分类无效、停用、无权使用或类型不匹配");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "INVALID_CATEGORY"
                ));
    }
    /**
     * 处理存钱目标不存在或无权访问。
     */
    @ExceptionHandler(SavingsGoalNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleSavingsGoalNotFound(
            SavingsGoalNotFoundException exception) {

        log.warn("存钱目标操作失败：目标不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "SAVINGS_GOAL_NOT_FOUND"
                ));
    }

    /**
     * 处理存钱记录不存在或无权访问。
     */
    @ExceptionHandler(SavingsRecordNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleSavingsRecordNotFound(
            SavingsRecordNotFoundException exception) {

        log.warn("存钱记录操作失败：记录不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "SAVINGS_RECORD_NOT_FOUND"
                ));
    }

    /**
     * 处理取出后余额将小于零的业务错误。
     */
    @ExceptionHandler(InsufficientSavingsBalanceException.class)
    public ResponseEntity<ApiErrorResponse> handleInsufficientSavingsBalance(
            InsufficientSavingsBalanceException exception) {

        log.warn("存钱记录操作失败：取出金额超过当前已存金额");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "INSUFFICIENT_SAVINGS_BALANCE"
                ));
    }

    /**
     * 处理目标当前状态不允许执行操作的冲突。
     */
    @ExceptionHandler(SavingsGoalStatusConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleSavingsGoalStatusConflict(
            SavingsGoalStatusConflictException exception) {

        log.warn("存钱目标操作失败：{}", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "SAVINGS_GOAL_STATUS_CONFLICT"
                ));
    }
    /**
     * 处理提醒不存在或无权访问。
     */
    @ExceptionHandler(ReminderNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleReminderNotFound(
            ReminderNotFoundException exception) {

        log.warn("提醒操作失败：提醒不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "REMINDER_NOT_FOUND"
                ));
    }
    /**
     * 处理通知不存在或无权访问。
     */
    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotificationNotFound(
            NotificationNotFoundException exception) {

        log.warn("通知操作失败：通知不存在或无权访问");

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        "NOTIFICATION_NOT_FOUND"
                ));
    }
    /**
     * 处理内部服务身份校验失败。
     */
    @ExceptionHandler(InternalAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleInternalAccess(
            InternalAccessException exception) {

        log.warn(
                "内部接口鉴权失败，errorCode={}",
                exception.getErrorCode()
        );

        return ResponseEntity
                .status(exception.getStatus())
                .body(ApiErrorResponse.failure(
                        exception.getMessage(),
                        exception.getErrorCode()
                ));
    }
    /**
     * 处理URL查询参数的日期、数字等类型转换错误。
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse>
    handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        log.warn(
                "请求参数类型转换失败，parameter={}",
                exception.getName()
        );

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ApiErrorResponse.failure(
                        "请求参数格式不正确，日期格式必须为YYYY-MM-DD",
                        "INVALID_PARAMETER"
                ));
    }
}