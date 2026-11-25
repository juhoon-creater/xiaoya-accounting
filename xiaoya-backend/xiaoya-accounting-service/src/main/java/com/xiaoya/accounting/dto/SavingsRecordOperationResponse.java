package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 新增或修改存钱记录后的响应数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsRecordOperationResponse {

    /** 新增或修改后的存钱记录。 */
    private SavingsRecordResponse record;

    /** 重新计算金额和进度后的存钱目标。 */
    private SavingsGoalResponse goal;
}