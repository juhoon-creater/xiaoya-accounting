package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

/**
 * 提醒接口统一返回的提醒数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReminderResponse {

    /** 提醒 ID。 */
    private Long id;

    /** 提醒类型：RENEWAL 或 FIXED_EXPENSE。 */
    private String reminderType;

    /** 提醒标题。 */
    private String title;

    /** 预计支出金额；未填写时为 null。 */
    private String amount;

    /** 下一次到期或扣费日期。 */
    private LocalDate nextDueDate;

    /** 提前多少天提醒。 */
    private Integer remindDaysBefore;

    /** 触发提醒的时间。 */
    private LocalTime remindTime;

    /** 重复周期：NONE、WEEKLY、MONTHLY 或 YEARLY。 */
    private String repeatType;

    /** 提醒状态：ACTIVE、PAUSED 或 COMPLETED。 */
    private String status;

    /** 用户备注；未填写时为 null。 */
    private String remark;

    /** 最近一次成功生成通知的时间。 */
    private OffsetDateTime lastTriggeredAt;

    /** 提醒创建时间。 */
    private OffsetDateTime createdAt;

    /** 提醒最后更新时间。 */
    private OffsetDateTime updatedAt;
}