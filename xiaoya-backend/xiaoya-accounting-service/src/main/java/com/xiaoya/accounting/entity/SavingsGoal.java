package com.xiaoya.accounting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 存钱目标实体，对应 savings_goals 表。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsGoal {

    /** 存钱目标主键。 */
    private Long id;

    /** 所属用户 ID，由 Gateway 传入的可信用户身份确定。 */
    private Long userId;

    /** 目标名称。 */
    private String name;

    /** 目标金额。 */
    private BigDecimal targetAmount;

    /** 目标开始日期。 */
    private LocalDate startDate;

    /** 计划完成日期。 */
    private LocalDate targetDate;

    /** 目标状态：ACTIVE、PAUSED 或 COMPLETED。 */
    private String status;

    /** 用户填写的目标备注。 */
    private String remark;

    /** 目标实际完成时间。 */
    private LocalDateTime completedAt;

    /** 软删除时间；为空表示目标没有被删除。 */
    private LocalDateTime deletedAt;

    /** 目标创建时间。 */
    private LocalDateTime createdAt;

    /** 目标最后更新时间。 */
    private LocalDateTime updatedAt;
}