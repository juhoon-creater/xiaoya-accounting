package com.xiaoya.accounting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 存钱记录实体，对应 savings_records 表。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsRecord {

    /** 存钱记录主键。 */
    private Long id;

    /** 所属存钱目标 ID。 */
    private Long goalId;

    /** 所属用户 ID，用于保证不同用户的数据隔离。 */
    private Long userId;

    /** 记录类型：DEPOSIT 表示存入，WITHDRAWAL 表示取出。 */
    private String recordType;

    /** 本次存入或取出的金额。 */
    private BigDecimal amount;

    /** 实际存入或取出的日期。 */
    private LocalDate recordDate;

    /** 本次操作的备注。 */
    private String remark;

    /** 记录创建时间。 */
    private LocalDateTime createdAt;

    /** 记录最后更新时间。 */
    private LocalDateTime updatedAt;
}