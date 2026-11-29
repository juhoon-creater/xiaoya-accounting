package com.xiaoya.ai.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * AI分析报告详情响应。
 *
 * 相比列表和生成响应，详情增加生成时的数据快照。
 */
public record AnalysisReportDetailResponse(
        Long id,
        String reportType,
        String periodMonth,
        Long savingsGoalId,
        String analysisContent,
        List<AnalysisSuggestionResponse> suggestions,
        String riskLevel,
        String modelName,
        String promptVersion,
        OffsetDateTime createdAt,
        JsonNode dataSnapshot) {
}