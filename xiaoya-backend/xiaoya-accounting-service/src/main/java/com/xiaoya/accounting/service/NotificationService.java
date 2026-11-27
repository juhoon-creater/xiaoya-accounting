package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.*;

/**
 * 应用内通知业务接口，对应接口文档 11.1 至 11.4。
 */
public interface NotificationService {

    /** 分页查询当前用户的通知。 */
    NotificationPageResponse listNotifications(
            Long userId,
            NotificationPageQueryRequest request
    );

    /** 查询当前用户的未读通知数量。 */
    NotificationUnreadCountResponse getUnreadCount(Long userId);

    /** 将当前用户的一条通知标记为已读。 */
    NotificationReadResponse markRead(
            Long userId,
            Long notificationId
    );

    /** 将当前用户的全部未读通知标记为已读。 */
    NotificationReadAllResponse markAllRead(Long userId);
}