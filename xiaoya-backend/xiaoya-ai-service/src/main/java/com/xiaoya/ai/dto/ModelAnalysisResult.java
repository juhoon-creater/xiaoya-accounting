package com.xiaoya.ai.dto;

import java.util.List;

/**
 * 大模型生成分析报告时必须返回的JSON结构。
 *
 * @param analysisContent 分析正文
 * @param suggestions 结构化建议
 * @param riskLevel LOW、MEDIUM或HIGH
 */
public record ModelAnalysisResult(
        String analysisContent,
        List<AnalysisSuggestionResponse> suggestions,
        String riskLevel) {
}