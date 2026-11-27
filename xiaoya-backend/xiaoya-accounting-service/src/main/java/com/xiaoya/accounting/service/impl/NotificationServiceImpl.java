package com.xiaoya.accounting.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.entity.Notification;
import com.xiaoya.accounting.exception.NotificationNotFoundException;
import com.xiaoya.accounting.mapper.NotificationMapper;
import com.xiaoya.accounting.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 应用内通知业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    /** 响应时间和已读时间统一使用上海时区。 */
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");

    private final NotificationMapper notificationMapper;

    /**
     * 根据已读状态和通知类型分页查询。
     */
    @Override
    @Transactional(readOnly = true)
    public NotificationPageResponse listNotifications(
            Long userId,
            NotificationPageQueryRequest request) {

        PageHelper.startPage(
                request.getPage(),
                request.getPageSize()
        );

        List<Notification> notifications =
                notificationMapper.selectPageByCondition(
                        userId,
                        request.getRead(),
                        request.getType()
                );

        PageInfo<Notification> pageInfo =
                new PageInfo<>(notifications);

        List<NotificationResponse> rows = notifications.stream()
                .map(this::toResponse)
                .toList();

        log.debug(
                "通知分页查询完成，userId={}, page={}, pageSize={}, total={}",
                userId,
                request.getPage(),
                request.getPageSize(),
                pageInfo.getTotal()
        );

        return new NotificationPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 查询当前用户的未读通知数量。
     */
    @Override
    @Transactional(readOnly = true)
    public NotificationUnreadCountResponse getUnreadCount(
            Long userId) {

        long count = notificationMapper.countUnread(userId);

        log.debug(
                "未读通知数量查询完成，userId={}, count={}",
                userId,
                count
        );

        return new NotificationUnreadCountResponse(count);
    }

    /**
     * 将一条通知标记为已读。
     *
     * 重复操作不会改变第一次阅读时间。
     */
    @Override
    @Transactional
    public NotificationReadResponse markRead(
            Long userId,
            Long notificationId) {

        Notification existing =
                notificationMapper.selectByIdAndUserId(
                        notificationId,
                        userId
                );

        if (existing == null) {
            log.warn(
                    "标记通知已读失败，通知不存在或无权访问，userId={}, notificationId={}",
                    userId,
                    notificationId
            );
            throw new NotificationNotFoundException();
        }

        if (!Boolean.TRUE.equals(existing.getRead())) {
            LocalDateTime readAt = LocalDateTime.now(ZONE_ID);

            notificationMapper.markReadByIdAndUserId(
                    notificationId,
                    userId,
                    readAt
            );
        }

        Notification updated =
                notificationMapper.selectByIdAndUserId(
                        notificationId,
                        userId
                );

        if (updated == null) {
            throw new NotificationNotFoundException();
        }

        log.info(
                "通知标记已读完成，userId={}, notificationId={}",
                userId,
                notificationId
        );

        return new NotificationReadResponse(
                updated.getRead(),
                toOffsetDateTime(updated.getReadAt())
        );
    }

    /**
     * 将当前用户的所有未读通知标记为已读。
     */
    @Override
    @Transactional
    public NotificationReadAllResponse markAllRead(Long userId) {
        LocalDateTime readAt = LocalDateTime.now(ZONE_ID);

        int updatedCount =
                notificationMapper.markAllReadByUserId(
                        userId,
                        readAt
                );

        log.info(
                "全部通知标记已读完成，userId={}, updatedCount={}",
                userId,
                updatedCount
        );

        return new NotificationReadAllResponse(updatedCount);
    }

    /**
     * 将通知实体转换为接口文档规定的响应字段。
     */
    private NotificationResponse toResponse(
            Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getNotificationType(),
                notification.getTitle(),
                notification.getContent(),
                notification.getRelatedType(),
                notification.getRelatedId(),
                notification.getRead(),
                toOffsetDateTime(notification.getReadAt()),
                toOffsetDateTime(notification.getCreatedAt())
        );
    }

    /**
     * 将数据库时间转换为带上海时区偏移的响应时间。
     */
    private OffsetDateTime toOffsetDateTime(
            LocalDateTime dateTime) {

        return dateTime == null
                ? null
                : dateTime.atZone(ZONE_ID).toOffsetDateTime();
    }
}