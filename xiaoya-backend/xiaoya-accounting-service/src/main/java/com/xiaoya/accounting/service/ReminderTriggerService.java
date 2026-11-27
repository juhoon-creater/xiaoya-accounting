package com.xiaoya.accounting.service;

import java.time.LocalDateTime;

/**
 * 到期提醒触发业务接口。
 */
public interface ReminderTriggerService {

    /**
     * 查询并处理当前时间之前已经到期的提醒。
     *
     * @param now 当前上海时间
     */
    void triggerDueReminders(LocalDateTime now);
}