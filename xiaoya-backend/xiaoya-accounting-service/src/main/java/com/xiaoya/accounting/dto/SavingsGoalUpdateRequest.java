package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 修改存钱目标接口的请求参数。
 */
@Data
public class SavingsGoalUpdateRequest {

    /** 修改后的目标名称。 */
    @NotBlank(message = "目标名称不能为空")
    @Size(max = 100, message = "目标名称不能超过 100 个字符")
    private String name;

    /** 修改后的目标金额，不能低于当前已存金额。 */
    @NotBlank(message = "目标金额不能为空")
    @Pattern(
            regexp = "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$",
            message = "目标金额格式不正确，最多保留两位小数"
    )
    @DecimalMin(value = "0.00", inclusive = false, message = "目标金额必须大于 0")
    private String targetAmount;

    /** 修改后的开始日期。 */
    @NotNull(message = "开始日期不能为空")
    private LocalDate startDate;

    /** 修改后的计划完成日期。 */
    @NotNull(message = "目标日期不能为空")
    private LocalDate targetDate;

    /** 目标状态，只允许接口文档规定的三种值。 */
    @NotBlank(message = "目标状态不能为空")
    @Pattern(
            regexp = "^(ACTIVE|PAUSED|COMPLETED)$",
            message = "目标状态只能是 ACTIVE、PAUSED 或 COMPLETED"
    )
    private String status;

    /** 修改后的备注，可选。 */
    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
}