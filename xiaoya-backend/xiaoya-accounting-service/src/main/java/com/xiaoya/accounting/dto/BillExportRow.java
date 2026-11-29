package com.xiaoya.accounting.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * bills.csv中的一行账单数据。
 */
@Data
public class BillExportRow {

    private Long id;
    private String transactionType;
    private Long categoryId;
    private String categoryName;
    private BigDecimal amount;
    private LocalDate transactionDate;
    private String remark;
    private String mood;
    private String sourceType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}