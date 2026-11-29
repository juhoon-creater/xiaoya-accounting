package com.xiaoya.ai.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 生成报告成功后的接口响应。
 */
public record AnalysisReportResponse(
        Long id,
        String reportType,
        String periodMonth,
        Long savingsGoalId,
        String analysisContent,
        List<AnalysisSuggestionResponse> suggestions,
        String riskLevel,
        String modelName,
        String promptVersion,
        OffsetDateTime createdAt) {
}