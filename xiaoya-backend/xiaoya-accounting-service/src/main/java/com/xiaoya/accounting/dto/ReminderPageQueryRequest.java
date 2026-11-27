package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 分页查询提醒接口的查询参数，对应接口文档 10.2。
 */
@Data
public class ReminderPageQueryRequest {

    /** 状态筛选；不传表示查询所有未删除提醒。 */
    @Pattern(
            regexp = "^(ACTIVE|PAUSED|COMPLETED)$",
            message = "提醒状态只能是 ACTIVE、PAUSED 或 COMPLETED"
    )
    private String status;

    /** 提醒类型筛选；不传表示查询全部类型。 */
    @Pattern(
            regexp = "^(RENEWAL|FIXED_EXPENSE)$",
            message = "提醒类型只能是 RENEWAL 或 FIXED_EXPENSE"
    )
    private String reminderType;

    @Min(value = 1, message = "页码必须大于或等于 1")
    private Integer page = 1;

    @Min(value = 1, message = "每页条数必须大于或等于 1")
    @Max(value = 100, message = "每页条数不能大于 100")
    private Integer pageSize = 20;
}