package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.AnalysisContextResponse;
import com.xiaoya.accounting.dto.BudgetMonthResponse;
import com.xiaoya.accounting.dto.MonthlyStatisticsResponse;
import com.xiaoya.accounting.dto.SavingsGoalResponse;
import com.xiaoya.accounting.enums.AnalysisReportType;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.service.AnalysisContextService;
import com.xiaoya.accounting.service.BudgetService;
import com.xiaoya.accounting.service.SavingsGoalService;
import com.xiaoya.accounting.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * AI分析数据快照业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalysisContextServiceImpl
        implements AnalysisContextService {

    private final StatisticsService statisticsService;
    private final BudgetService budgetService;
    private final SavingsGoalService savingsGoalService;

    /**
     * 按报告类型组合已由各业务服务计算的数据。
     */
    @Override
    public AnalysisContextResponse getAnalysisContext(
            Long userId,
            String reportType,
            String month,
            Long savingsGoalId) {

        AnalysisReportType type =
                parseReportType(reportType);

        String actualMonth = null;
        MonthlyStatisticsResponse currentMonth = null;
        MonthlyStatisticsResponse previousMonth = null;
        BudgetMonthResponse budget = null;
        SavingsGoalResponse savingsGoal = null;

        if (type == AnalysisReportType.MONTHLY_CONSUMPTION
                || type == AnalysisReportType.COMPREHENSIVE) {

            YearMonth yearMonth = parseMonth(month);
            actualMonth = yearMonth.toString();

            currentMonth =
                    statisticsService.getMonthlyStatistics(
                            userId,
                            actualMonth
                    );

            previousMonth =
                    statisticsService.getMonthlyStatistics(
                            userId,
                            yearMonth.minusMonths(1).toString()
                    );

            budget = budgetService.getMonthlyBudget(
                    userId,
                    actualMonth
            );
        }

        if (type == AnalysisReportType.SAVINGS_GOAL
                || type == AnalysisReportType.COMPREHENSIVE) {

            if (savingsGoalId == null || savingsGoalId <= 0) {
                throw new InvalidParameterException(
                        "该报告类型必须提供合法的savingsGoalId"
                );
            }

            savingsGoal = savingsGoalService.getGoal(
                    userId,
                    savingsGoalId
            );
        }

        log.info(
                "AI分析数据快照生成完成，userId={}, reportType={}, month={}, savingsGoalId={}",
                userId,
                type,
                actualMonth,
                savingsGoalId
        );

        return new AnalysisContextResponse(
                type.name(),
                actualMonth,
                currentMonth,
                previousMonth,
                budget,
                savingsGoal
        );
    }

    /**
     * 校验报告类型必须属于接口文档规定的枚举。
     */
    private AnalysisReportType parseReportType(
            String reportType) {

        if (reportType == null || reportType.isBlank()) {
            throw new InvalidParameterException(
                    "reportType不能为空"
            );
        }

        try {
            return AnalysisReportType.valueOf(
                    reportType.trim()
            );
        } catch (IllegalArgumentException exception) {
            throw new InvalidParameterException(
                    "reportType必须是MONTHLY_CONSUMPTION、SAVINGS_GOAL或COMPREHENSIVE"
            );
        }
    }

    /**
     * 校验条件必填的月份参数。
     */
    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException
                 | NullPointerException exception) {
            throw new InvalidParameterException(
                    "该报告类型必须提供格式为YYYY-MM的month"
            );
        }
    }
}