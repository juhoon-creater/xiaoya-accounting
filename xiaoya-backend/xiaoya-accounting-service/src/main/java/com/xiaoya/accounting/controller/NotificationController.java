package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.common.ApiResponse;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 应用内通知接口控制器，对应接口文档 11.1 至 11.4。
 */
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** 分页查询当前用户的通知。 */
    @GetMapping
    public ApiResponse<NotificationPageResponse> listNotifications(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @ModelAttribute NotificationPageQueryRequest request) {

        return ApiResponse.success(
                notificationService.listNotifications(
                        userId,
                        request
                )
        );
    }

    /** 查询当前用户的未读通知数量。 */
    @GetMapping("/unread-count")
    public ApiResponse<NotificationUnreadCountResponse> getUnreadCount(
            @RequestHeader("X-User-Id") Long userId) {

        return ApiResponse.success(
                notificationService.getUnreadCount(userId)
        );
    }

    /** 将一条通知标记为已读。 */
    @PutMapping("/{notificationId}/read")
    public ApiResponse<NotificationReadResponse> markRead(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long notificationId) {

        return ApiResponse.success(
                notificationService.markRead(
                        userId,
                        notificationId
                )
        );
    }

    /** 将当前用户的全部未读通知标记为已读。 */
    @PutMapping("/read-all")
    public ApiResponse<NotificationReadAllResponse> markAllRead(
            @RequestHeader("X-User-Id") Long userId) {

        return ApiResponse.success(
                notificationService.markAllRead(userId)
        );
    }
}