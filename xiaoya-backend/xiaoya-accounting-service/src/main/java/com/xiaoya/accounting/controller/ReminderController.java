package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.common.ApiResponse;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.service.ReminderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 提醒设置接口控制器，对应接口文档 10.1 至 10.5。
 */
@RestController
@RequestMapping("/reminders")
@RequiredArgsConstructor
public class ReminderController {

    /** 提醒业务对象，由构造器注入。 */
    private final ReminderService reminderService;

    /** 创建当前用户的提醒。 */
    @PostMapping
    public ResponseEntity<ApiResponse<ReminderResponse>> createReminder(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody ReminderCreateRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        reminderService.createReminder(userId, request)
                ));
    }

    /** 根据状态和类型分页查询当前用户的提醒。 */
    @GetMapping
    public ApiResponse<ReminderPageResponse> listReminders(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @ModelAttribute ReminderPageQueryRequest request) {

        return ApiResponse.success(
                reminderService.listReminders(userId, request)
        );
    }

    /** 查询当前用户的一项提醒详情。 */
    @GetMapping("/{reminderId}")
    public ApiResponse<ReminderResponse> getReminder(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long reminderId) {

        return ApiResponse.success(
                reminderService.getReminder(userId, reminderId)
        );
    }

    /** 修改当前用户的一项提醒。 */
    @PutMapping("/{reminderId}")
    public ApiResponse<ReminderResponse> updateReminder(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long reminderId,
            @Valid @RequestBody ReminderUpdateRequest request) {

        return ApiResponse.success(
                reminderService.updateReminder(
                        userId,
                        reminderId,
                        request
                )
        );
    }

    /** 软删除当前用户的一项提醒。 */
    @DeleteMapping("/{reminderId}")
    public ApiResponse<Void> deleteReminder(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long reminderId) {

        reminderService.deleteReminder(userId, reminderId);
        return ApiResponse.success(null);
    }
}