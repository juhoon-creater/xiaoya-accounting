package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.*;

/**
 * 提醒设置业务接口，对应接口文档 10.1 至 10.5。
 */
public interface ReminderService {

    ReminderResponse createReminder(
            Long userId,
            ReminderCreateRequest request
    );

    ReminderPageResponse listReminders(
            Long userId,
            ReminderPageQueryRequest request
    );

    ReminderResponse getReminder(Long userId, Long reminderId);

    ReminderResponse updateReminder(
            Long userId,
            Long reminderId,
            ReminderUpdateRequest request
    );

    void deleteReminder(Long userId, Long reminderId);
}