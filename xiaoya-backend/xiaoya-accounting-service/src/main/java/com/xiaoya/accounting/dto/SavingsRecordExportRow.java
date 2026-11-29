package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * savings-records.csv中的一行存取记录。
 */
@Data
public class SavingsRecordExportRow {

    private Long id;
    private Long goalId;
    private String goalName;
    private String recordType;
    private BigDecimal amount;
    private LocalDate recordDate;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}