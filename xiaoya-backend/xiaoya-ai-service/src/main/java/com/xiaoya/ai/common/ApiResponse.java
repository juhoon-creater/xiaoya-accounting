package com.xiaoya.ai.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AI 服务统一成功响应结构。
 *
 * @param <T> 实际响应数据类型
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    /**
     * 业务状态码，1 表示成功。
     */
    private Integer code;

    /**
     * 响应说明。
     */
    private String msg;

    /**
     * 实际响应数据。
     */
    private T data;

    /**
     * 创建统一成功响应。
     *
     * @param data 实际响应数据
     * @param <T> 数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(1, "success", data);
    }
}