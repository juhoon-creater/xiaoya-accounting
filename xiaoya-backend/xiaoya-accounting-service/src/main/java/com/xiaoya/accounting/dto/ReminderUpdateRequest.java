package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 创建提醒接口的请求参数，对应接口文档 10.1。
 */
@Data
public class ReminderUpdateRequest {

    @NotBlank(message = "提醒类型不能为空")
    @Pattern(
            regexp = "^(RENEWAL|FIXED_EXPENSE)$",
            message = "提醒类型只能是 RENEWAL 或 FIXED_EXPENSE"
    )
    private String reminderType;

    @NotBlank(message = "提醒标题不能为空")
    @Size(max = 100, message = "提醒标题不能超过 100 个字符")
    private String title;

    /** 金额可选；传入时必须大于 0，最多两位小数。 */
    @Pattern(
            regexp = "^(0|[1-9][0-9]{0,9})(\\.[0-9]{1,2})?$",
            message = "金额格式不正确，最多保留两位小数"
    )
    @DecimalMin(
            value = "0.00",
            inclusive = false,
            message = "金额必须大于 0"
    )
    private String amount;

    @NotNull(message = "下一次到期日期不能为空")
    private LocalDate nextDueDate;

    @NotNull(message = "提前提醒天数不能为空")
    @Min(value = 0, message = "提前提醒天数不能小于 0")
    @Max(value = 365, message = "提前提醒天数不能大于 365")
    private Integer remindDaysBefore;

    /** JSON 格式为 HH:mm:ss，例如 09:00:00。 */
    @NotNull(message = "提醒时间不能为空")
    private LocalTime remindTime;

    @NotBlank(message = "重复周期不能为空")
    @Pattern(
            regexp = "^(NONE|WEEKLY|MONTHLY|YEARLY)$",
            message = "重复周期只能是 NONE、WEEKLY、MONTHLY 或 YEARLY"
    )
    private String repeatType;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;
    /** 修改后的提醒状态。 */
    @NotBlank(message = "提醒状态不能为空")
    @Pattern(
            regexp = "^(ACTIVE|PAUSED|COMPLETED)$",
            message = "提醒状态只能是 ACTIVE、PAUSED 或 COMPLETED"
    )
    private String status;
}