package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 存钱记录接口返回的记录数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsRecordResponse {

    /** 存钱记录 ID。 */
    private Long id;

    /** 所属存钱目标 ID。 */
    private Long goalId;

    /** 记录类型：DEPOSIT 或 WITHDRAWAL。 */
    private String recordType;

    /** 操作金额，以字符串形式返回。 */
    private String amount;

    /** 实际操作日期。 */
    private LocalDate recordDate;

    /** 记录备注，未填写时为 null。 */
    private String remark;

    /** 记录创建时间。 */
    private OffsetDateTime createdAt;

    /** 记录最后更新时间。 */
    private OffsetDateTime updatedAt;
}