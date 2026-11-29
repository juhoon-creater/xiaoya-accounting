package com.xiaoya.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * AI分析报告分页查询参数。
 */
@Data
public class AnalysisReportPageQueryRequest {

    /** 不传表示查询所有报告类型。 */
    @Pattern(
            regexp = "^(MONTHLY_CONSUMPTION|SAVINGS_GOAL|COMPREHENSIVE)$",
            message = "reportType不合法"
    )
    private String reportType;

    /** 不传表示不按月份筛选。 */
    @Pattern(
            regexp = "^\\d{4}-(0[1-9]|1[0-2])$",
            message = "month格式必须为YYYY-MM"
    )
    private String month;

    @Min(value = 1, message = "页码必须大于或等于1")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于或等于1")
    @Max(value = 100, message = "每页条数不能超过100")
    private Integer pageSize = 20;
}