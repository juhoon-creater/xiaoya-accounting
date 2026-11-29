package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 提供给AI服务的财务分析数据快照。
 *
 * 所有金额、比例和进度都由记账服务计算，
 * AI服务只负责解释这些结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisContextResponse {

    /** 报告类型。 */
    private String reportType;

    /** 分析月份，存钱目标报告可以为null。 */
    private String month;

    /** 当前分析月份的收支、分类和心情统计。 */
    private MonthlyStatisticsResponse currentMonth;

    /** 上一个月份的统计，用于环比分析。 */
    private MonthlyStatisticsResponse previousMonth;

    /** 当前月份的预算和使用情况。 */
    private BudgetMonthResponse budget;

    /** 指定存钱目标的实时进度。 */
    private SavingsGoalResponse savingsGoal;
}