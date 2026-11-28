package com.xiaoya.ai.common;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * AI 服务统一失败响应结构。
 */
@Data
@AllArgsConstructor
public class ApiErrorResponse {

    /** 业务状态码，0 表示失败。 */
    private Integer code;

    /** 面向用户的错误说明。 */
    private String msg;

    /** 前端判断错误类型使用的稳定错误码。 */
    private String errorCode;

    /** 失败响应中的数据固定为 null。 */
    private Object data;

    /**
     * 创建统一失败响应。
     *
     * @param message 错误说明
     * @param errorCode 稳定错误码
     * @return 失败响应
     */
    public static ApiErrorResponse failure(
            String message,
            String errorCode) {
        return new ApiErrorResponse(
                0,
                message,
                errorCode,
                null
        );
    }
}