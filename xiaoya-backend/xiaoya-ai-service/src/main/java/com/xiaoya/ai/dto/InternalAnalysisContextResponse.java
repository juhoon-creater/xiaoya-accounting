package com.xiaoya.ai.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 记账服务返回给AI服务的分析数据快照。
 *
 * 顶层字段保持明确类型，内部财务数据保留为JSON，
 * 便于原样交给大模型并保存为历史快照。
 */
public record InternalAnalysisContextResponse(
        String reportType,
        String month,
        JsonNode currentMonth,
        JsonNode previousMonth,
        JsonNode budget,
        JsonNode savingsGoal) {
}