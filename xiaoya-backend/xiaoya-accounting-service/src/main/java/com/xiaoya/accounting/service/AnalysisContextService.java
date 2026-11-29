package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.AnalysisContextResponse;

/**
 * AI分析数据快照业务接口。
 */
public interface AnalysisContextService {

    /**
     * 根据报告类型组合当前用户的分析数据。
     */
    AnalysisContextResponse getAnalysisContext(
            Long userId,
            String reportType,
            String month,
            Long savingsGoalId
    );
}