package com.xiaoya.accounting.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 记账数据导出的日期筛选参数。
 */
@Data
public class AccountingExportQueryRequest {

    /**
     * 导出开始日期。
     *
     * 必须与endDate同时提供。
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    /**
     * 导出结束日期。
     *
     * 必须与startDate同时提供。
     */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;
}