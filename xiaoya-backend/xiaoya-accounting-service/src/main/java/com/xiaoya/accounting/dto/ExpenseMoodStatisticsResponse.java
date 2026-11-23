package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 月度统计中的消费心情统计。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseMoodStatisticsResponse {

    /** 消费时的心情。 */
    private String mood;

    /** 该心情对应的支出金额。 */
    private String amount;

    /** 该心情对应的账单数量。 */
    private Long billCount;

    /** 该金额占月度总支出的比例。 */
    private String ratio;
}