package com.xiaoya.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 生成AI分析报告的请求参数。
 */
@Data
public class AnalysisReportCreateRequest {

    /** 客户端生成的UUID，用于防止重复生成。 */
    @NotBlank(message = "requestId不能为空")
    @Size(max = 64, message = "requestId长度不能超过64")
    private String requestId;

    /** MONTHLY_CONSUMPTION、SAVINGS_GOAL或COMPREHENSIVE。 */
    @NotBlank(message = "reportType不能为空")
    private String reportType;

    /** 月度和综合报告必填，格式为YYYY-MM。 */
    private String month;

    /** 存钱目标和综合报告必填。 */
    @Positive(message = "savingsGoalId必须大于0")
    private Long savingsGoalId;
}