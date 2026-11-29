package com.xiaoya.ai.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * AI分析报告数据库实体。
 */
@Data
public class AiAnalysisReport {

    private Long id;
    private Long userId;
    private String reportType;

    /** 分析月份，数据库统一保存当月第一天。 */
    private LocalDate periodMonth;

    private Long savingsGoalId;

    /** 记账服务计算结果的JSON快照。 */
    private String dataSnapshot;

    /** 大模型生成的分析正文。 */
    private String analysisContent;

    /** 结构化建议列表JSON。 */
    private String suggestions;

    /** LOW、MEDIUM或HIGH。 */
    private String riskLevel;

    private String modelName;
    private String promptVersion;
    private String requestId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}