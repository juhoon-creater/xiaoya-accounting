package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 标记单条通知已读后的响应数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationReadResponse {

    /** 标记后的已读状态。 */
    private Boolean read;

    /** 实际标记已读的时间。 */
    private OffsetDateTime readAt;
}