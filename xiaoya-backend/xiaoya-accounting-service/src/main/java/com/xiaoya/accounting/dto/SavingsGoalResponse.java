package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 存钱目标接口统一返回的目标数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsGoalResponse {

    /** 目标 ID。 */
    private Long id;

    /** 目标名称。 */
    private String name;

    /** 目标金额，按接口约定以字符串返回。 */
    private String targetAmount;

    /** 当前已存金额，即存入总额减去取出总额。 */
    private String savedAmount;

    /** 剩余金额，最小为 0。 */
    private String remainingAmount;

    /** 存钱完成比例，可以大于 1。 */
    private String progressRatio;

    /** 已用时间比例，范围为 0 到 1。 */
    private String timeProgressRatio;

    /** 根据剩余金额和剩余时间计算的建议每周存入金额。 */
    private String suggestedWeeklyAmount;

    /** 根据剩余金额和剩余时间计算的建议每月存入金额。 */
    private String suggestedMonthlyAmount;

    /** 目标开始日期。 */
    private LocalDate startDate;

    /** 计划完成日期。 */
    private LocalDate targetDate;

    /** 目标状态：ACTIVE、PAUSED 或 COMPLETED。 */
    private String status;

    /** 目标备注，未填写时为 null。 */
    private String remark;

    /** 实际完成时间，未完成时为 null。 */
    private OffsetDateTime completedAt;

    /** 目标创建时间。 */
    private OffsetDateTime createdAt;

    /** 目标最后更新时间。 */
    private OffsetDateTime updatedAt;
}