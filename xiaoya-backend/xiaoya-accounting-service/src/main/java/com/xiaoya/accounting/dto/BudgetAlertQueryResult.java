package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 定时任务查询分类预算使用情况的内部对象。
 *
 * 该对象只在后端内部使用，不直接返回给前端。
 */
@Data
public class BudgetAlertQueryResult {

    /** 月预算主记录 ID。 */
    private Long monthlyBudgetId;
    /** 分类预算明细 ID，用作通知关联对象 ID。 */
    private Long categoryBudgetId;

    /** 预算所属用户 ID。 */
    private Long userId;

    /** 预算月份，统一保存为当月第一天。 */
    private LocalDate budgetMonth;

    /** 分类 ID。 */
    private Long categoryId;

    /** 分类名称，用于生成通知内容。 */
    private String categoryName;

    /** 分类预算金额。 */
    private BigDecimal budgetAmount;

    /** 该分类当月已经支出的金额。 */
    private BigDecimal usedAmount;
}