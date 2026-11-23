package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 月度收支趋势中的单月数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyTrendResponse {

    /** 月份，格式为YYYY-MM。 */
    private String month;

    /** 当月收入，保留两位小数。 */
    private String income;

    /** 当月支出，保留两位小数。 */
    private String expense;

    /** 当月结余，即收入减去支出。 */
    private String balance;

    /** 当月账单数量。 */
    private Long billCount;
}