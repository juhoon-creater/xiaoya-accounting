package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 查询未读通知数量的响应数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationUnreadCountResponse {

    /** 当前用户的未读通知数量。 */
    private Long count;
}