package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * MyBatis查询得到的单月收支趋势汇总。
 */
@Data
public class MonthlyTrendQueryResult {

    /** 统计月份，格式为YYYY-MM。 */
    private String month;

    /** 当月收入。 */
    private BigDecimal income;

    /** 当月支出。 */
    private BigDecimal expense;

    /** 当月账单数量。 */
    private Long billCount;
}