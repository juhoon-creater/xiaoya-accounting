package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.*;

/**
 * 存钱记录业务接口，对应接口文档 9.6 至 9.9。
 */
public interface SavingsRecordService {

    /**
     * 为指定目标新增一条存入或取出记录。
     */
    SavingsRecordOperationResponse createRecord(
            Long userId,
            Long goalId,
            SavingsRecordRequest request
    );

    /**
     * 分页查询指定目标的存钱记录。
     */
    SavingsRecordPageResponse listRecords(
            Long userId,
            Long goalId,
            SavingsRecordPageQueryRequest request
    );

    /**
     * 修改指定目标下的一条存钱记录。
     */
    SavingsRecordOperationResponse updateRecord(
            Long userId,
            Long goalId,
            Long recordId,
            SavingsRecordRequest request
    );

    /**
     * 删除一条存钱记录并返回重新计算后的目标。
     */
    SavingsGoalResponse deleteRecord(
            Long userId,
            Long goalId,
            Long recordId
    );
}