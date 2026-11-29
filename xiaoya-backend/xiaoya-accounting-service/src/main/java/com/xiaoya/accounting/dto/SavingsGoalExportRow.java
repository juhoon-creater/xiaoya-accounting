package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * savings-goals.csv中的一行存钱目标数据。
 */
@Data
public class SavingsGoalExportRow {

    private Long id;
    private String name;
    private BigDecimal targetAmount;
    private LocalDate startDate;
    private LocalDate targetDate;
    private String status;
    private String remark;
    private LocalDateTime completedAt;
    private LocalDateTime deletedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}