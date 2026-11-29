package com.xiaoya.ai.controller;

import com.xiaoya.ai.common.ApiResponse;
import com.xiaoya.ai.dto.*;
import com.xiaoya.ai.service.AnalysisReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * AI财务分析报告接口。
 */
@RestController
@RequestMapping("/ai/reports")
@RequiredArgsConstructor
public class AnalysisReportController {

    /** AI分析报告业务服务。 */
    private final AnalysisReportService analysisReportService;

    /**
     * 获取财务数据快照、调用模型并保存分析报告。
     *
     * @param userId Gateway验证Token后写入的用户ID
     * @param request 报告类型和分析范围
     * @return 已生成并保存的报告
     */
    @PostMapping
    public ResponseEntity<ApiResponse<AnalysisReportResponse>>
    createReport(
            @RequestHeader("X-User-Id") Long userId,
            @Valid
            @RequestBody AnalysisReportCreateRequest request) {

        AnalysisReportResponse response =
                analysisReportService.createReport(
                        userId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }/**
     * 分页查询当前用户的AI分析报告。
     */
    @GetMapping
    public ApiResponse<AnalysisReportPageResponse> listReports(
            @RequestHeader("X-User-Id") Long userId,
            @Valid
            @ModelAttribute
            AnalysisReportPageQueryRequest request) {

        return ApiResponse.success(
                analysisReportService.listReports(
                        userId,
                        request
                )
        );
    }

    /**
     * 查询当前用户的一份AI分析报告详情。
     */
    @GetMapping("/{reportId}")
    public ApiResponse<AnalysisReportDetailResponse> getReport(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long reportId) {

        return ApiResponse.success(
                analysisReportService.getReport(
                        userId,
                        reportId
                )
        );
    }

    /**
     * 物理删除当前用户的一份AI分析报告。
     */
    @DeleteMapping("/{reportId}")
    public ApiResponse<Void> deleteReport(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long reportId) {

        analysisReportService.deleteReport(
                userId,
                reportId
        );

        return ApiResponse.success(null);
    }
}