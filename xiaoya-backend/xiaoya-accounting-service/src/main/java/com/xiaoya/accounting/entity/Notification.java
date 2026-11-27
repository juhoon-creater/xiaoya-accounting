package com.xiaoya.accounting.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 应用内通知实体，对应 notifications 表。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    /** 通知主键。 */
    private Long id;

    /** 接收通知的用户 ID。 */
    private Long userId;

    /** 通知类型，例如 REMINDER、BUDGET_WARNING 或 SAVINGS_DUE。 */
    private String notificationType;

    /** 通知标题。 */
    private String title;

    /** 展示给用户的通知正文。 */
    private String content;

    /** 关联业务对象类型，例如 REMINDER 或 SAVINGS_GOAL。 */
    private String relatedType;

    /** 关联业务对象 ID。 */
    private Long relatedId;

    /** 是否已经被用户阅读。 */
    private Boolean read;

    /** 用户阅读通知的时间。 */
    private LocalDateTime readAt;
    /** 防止同一业务事件重复生成通知的唯一业务键。 */
    private String businessKey;

    /** 通知创建时间。 */
    private LocalDateTime createdAt;
    /** 通知最后更新时间。 */
    private LocalDateTime updatedAt;
}