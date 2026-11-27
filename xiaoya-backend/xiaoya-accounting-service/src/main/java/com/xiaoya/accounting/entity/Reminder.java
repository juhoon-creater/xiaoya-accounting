package com.xiaoya.accounting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 提醒设置实体，对应 reminders 表。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Reminder {

    /** 提醒主键。 */
    private Long id;

    /** 所属用户 ID，由 Gateway 提供的可信身份确定。 */
    private Long userId;

    /** 提醒类型：RENEWAL 或 FIXED_EXPENSE。 */
    private String reminderType;

    /** 提醒标题。 */
    private String title;

    /** 相关金额；不涉及金额时可以为空。 */
    private BigDecimal amount;

    /** 下一次实际到期日期。 */
    private LocalDate nextDueDate;

    /** 提前多少天提醒。 */
    private Integer remindDaysBefore;

    /** 每天触发提醒的时间。 */
    private LocalTime remindTime;

    /** 重复周期：NONE、WEEKLY、MONTHLY 或 YEARLY。 */
    private String repeatType;

    /** 提醒状态：ACTIVE、PAUSED 或 COMPLETED。 */
    private String status;

    /** 用户填写的备注。 */
    private String remark;

    /** 最近一次成功生成通知的时间。 */
    private LocalDateTime lastTriggeredAt;

    /** 软删除时间；为空表示未删除。 */
    private LocalDateTime deletedAt;

    /** 提醒创建时间。 */
    private LocalDateTime createdAt;

    /** 提醒最后更新时间。 */
    private LocalDateTime updatedAt;
}