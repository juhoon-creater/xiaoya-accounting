package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * budgets.csv中的一行分类预算数据。
 */
@Data
public class BudgetExportRow {

    /** 预算月份，数据库中保存为当月第一天。 */
    private LocalDate budgetMonth;

    /** 该月所有分类预算合计。 */
    private BigDecimal totalBudgetAmount;

    private Long categoryId;
    private String categoryName;

    /** 当前分类设置的预算金额。 */
    private BigDecimal categoryBudgetAmount;
}