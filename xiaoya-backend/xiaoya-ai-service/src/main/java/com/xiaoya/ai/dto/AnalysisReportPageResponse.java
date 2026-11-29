package com.xiaoya.ai.dto;

import java.util.List;

/**
 * AI分析报告分页响应。
 */
public record AnalysisReportPageResponse(
        Long total,
        Integer page,
        Integer pageSize,
        List<AnalysisReportResponse> rows) {
}