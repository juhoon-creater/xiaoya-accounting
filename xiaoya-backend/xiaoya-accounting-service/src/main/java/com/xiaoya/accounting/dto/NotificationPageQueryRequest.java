package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 分页查询通知接口的查询参数，对应接口文档 11.1。
 */
@Data
public class NotificationPageQueryRequest {

    /** 是否已读；不传表示查询全部通知。 */
    private Boolean read;

    /** 通知类型；不传表示查询全部类型。 */
    @Pattern(
            regexp = "^(REMINDER|BUDGET_WARNING|BUDGET_EXCEEDED|SAVINGS_DUE|SAVINGS_BEHIND|CONSUMPTION_ANOMALY|AI_SUGGESTION)$",
            message = "通知类型不合法"
    )
    private String type;

    @Min(value = 1, message = "页码必须大于或等于 1")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于或等于 1")
    @Max(value = 100, message = "每页条数不能大于 100")
    private Integer pageSize = 20;
}