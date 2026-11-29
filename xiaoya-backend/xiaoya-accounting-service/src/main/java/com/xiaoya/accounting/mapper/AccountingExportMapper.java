package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.dto.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 查询当前用户需要导出的记账数据。
 */
@Mapper
public interface AccountingExportMapper {

    /**
     * 查询账单，日期范围按transaction_date筛选。
     */
    List<BillExportRow> selectBills(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * 查询分类预算，月份范围使用每月第一天。
     */
    List<BudgetExportRow> selectBudgets(
            @Param("userId") Long userId,
            @Param("startMonth") LocalDate startMonth,
            @Param("endMonth") LocalDate endMonth
    );

    /**
     * 查询与日期范围存在交集的存钱目标。
     */
    List<SavingsGoalExportRow> selectSavingsGoals(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    /**
     * 查询存入和取出记录，按record_date筛选。
     */
    List<SavingsRecordExportRow> selectSavingsRecords(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}