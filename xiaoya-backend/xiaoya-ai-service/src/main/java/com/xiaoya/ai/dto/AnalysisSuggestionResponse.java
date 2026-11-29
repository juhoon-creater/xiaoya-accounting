package com.xiaoya.ai.dto;

/**
 * AI报告中的一条可执行建议。
 *
 * @param type 建议类型
 * @param priority LOW、MEDIUM或HIGH
 * @param content 建议内容
 */
public record AnalysisSuggestionResponse(
        String type,
        String priority,
        String content) {
}