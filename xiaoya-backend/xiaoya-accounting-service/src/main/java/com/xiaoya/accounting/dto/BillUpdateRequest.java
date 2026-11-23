package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

/**
 * 修改账单的请求参数。
 * 不包含sourceType，确保修改账单时不能改变原始来源。
 */
@Data
public class BillUpdateRequest {

    @NotBlank(message = "收支类型不能为空")
    @Pattern(
            regexp = "^(EXPENSE|INCOME)$",
            message = "收支类型只能是EXPENSE或INCOME"
    )
    private String transactionType;

    @NotNull(message = "分类ID不能为空")
    @Positive(message = "分类ID必须大于0")
    private Long categoryId;

    @NotBlank(message = "金额不能为空")
    @Pattern(
            regexp = "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$",
            message = "金额格式不正确，最多保留两位小数"
    )
    @DecimalMin(
            value = "0.00",
            inclusive = false,
            message = "金额必须大于0"
    )
    private String amount;

    @NotNull(message = "记账日期不能为空")
    private LocalDate transactionDate;

    @Size(max = 500, message = "备注不能超过500个字符")
    private String remark;

    /** 心情标签可选。 */
    private String mood;
}