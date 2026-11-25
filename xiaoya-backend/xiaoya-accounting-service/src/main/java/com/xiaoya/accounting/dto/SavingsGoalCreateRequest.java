package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 创建存钱目标接口的请求参数。
 */
@Data
public class SavingsGoalCreateRequest {

    /** 目标名称，例如“购买电脑”。 */
    @NotBlank(message = "目标名称不能为空")
    @Size(max = 100, message = "目标名称不能超过 100 个字符")
    private String name;

    /** 目标金额，按照接口约定使用字符串接收。 */
    @NotBlank(message = "目标金额不能为空")
    @Pattern(
            regexp = "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$",
            message = "目标金额格式不正确，最多保留两位小数"
    )
    @DecimalMin(value = "0.00", inclusive = false, message = "目标金额必须大于 0")
    private String targetAmount;

    /** 存钱计划开始日期。 */
    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    /** 计划完成日期，不能早于开始日期。 */
    @NotNull(message = "目标日期不能为空")
    private LocalDate targetDate;

    /** 目标备注，可选。 */
    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}