package com.xiaoya.ai.service;

import com.xiaoya.ai.dto.*;

/**
 * AI分析报告业务接口。
 */
public interface AnalysisReportService {

    /**
     * 获取记账数据、调用大模型并保存分析报告。
     *
     * 同一用户使用相同requestId重复调用时，
     * 必须返回已有报告，不能再次调用模型。
     */
    AnalysisReportResponse createReport(
            Long userId,
            AnalysisReportCreateRequest request
    );
    /**
     * 分页查询当前用户的分析报告。
     */
    AnalysisReportPageResponse listReports(
            Long userId,
            AnalysisReportPageQueryRequest request
    );

    /**
     * 查询当前用户的一份报告详情。
     */
    AnalysisReportDetailResponse getReport(
            Long userId,
            Long reportId
    );

    /**
     * 物理删除当前用户的一份报告。
     */
    void deleteReport(
            Long userId,
            Long reportId
    );
}