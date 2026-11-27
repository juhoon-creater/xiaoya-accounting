package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 全部标记已读后的响应数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationReadAllResponse {

    /** 本次实际更新为已读状态的通知数量。 */
    private Integer updatedCount;
}