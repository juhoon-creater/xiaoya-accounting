package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 存钱通知定时任务使用的内部查询结果。
 *
 * 不直接作为公开接口响应。
 */
@Data
public class SavingsAlertQueryResult {

    /** 存钱目标 ID。 */
    private Long goalId;

    /** 目标所属用户 ID。 */
    private Long userId;

    /** 目标名称，用于生成通知标题和内容。 */
    private String goalName;

    /** 目标金额。 */
    private BigDecimal targetAmount;

    /** 根据存钱记录汇总出的当前已存金额。 */
    private BigDecimal savedAmount;

    /** 目标开始日期。 */
    private LocalDate startDate;

    /** 目标截止日期。 */
    private LocalDate targetDate;
}