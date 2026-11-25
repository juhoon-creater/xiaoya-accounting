package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 新增或修改存钱记录的请求参数。
 */
@Data
public class SavingsRecordRequest {

    /** 操作类型：DEPOSIT 表示存入，WITHDRAWAL 表示取出。 */
    @NotBlank(message = "记录类型不能为空")
    @Pattern(
            regexp = "^(DEPOSIT|WITHDRAWAL)$",
            message = "记录类型只能是 DEPOSIT 或 WITHDRAWAL"
    )
    private String recordType;

    /** 本次操作金额，按照接口约定使用字符串接收。 */
    @NotBlank(message = "金额不能为空")
    @Pattern(
            regexp = "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$",
            message = "金额格式不正确，最多保留两位小数"
    )
    @DecimalMin(value = "0.00", inclusive = false, message = "金额必须大于 0")
    private String amount;

    /** 实际存入或取出的日期。 */
    @NotNull(message = "记录日期不能为空")
    private LocalDate recordDate;

    /** 本次操作备注，可选。 */
    @Size(max = 300, message = "记录备注不能超过 300 个字符")
    private String remark;
}