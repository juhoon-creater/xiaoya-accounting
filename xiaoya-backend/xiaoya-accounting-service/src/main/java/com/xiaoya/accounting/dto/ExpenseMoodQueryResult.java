package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * MyBatis查询某种消费心情的支出汇总结果。
 */
@Data
public class ExpenseMoodQueryResult {

    /** 心情；未填写时统一返回“未知”。 */
    private String mood;

    /** 该心情对应的支出总额。 */
    private BigDecimal amount;

    /** 该心情对应的支出账单数量。 */
    private Long billCount;
}