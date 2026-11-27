package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.mapper.ReminderMapper;
import com.xiaoya.accounting.service.ReminderTriggerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 到期提醒触发业务实现。
 *
 * 负责查询到期提醒，并协调单条提醒处理器逐一执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderTriggerServiceImpl
        implements ReminderTriggerService {

    private final ReminderMapper reminderMapper;
    private final ReminderTriggerProcessor processor;

    /**
     * 扫描并处理当前已经到期的提醒。
     */
    @Override
    public void triggerDueReminders(LocalDateTime now) {
        List<Long> reminderIds =
                reminderMapper.selectDueReminderIds(now);

        if (reminderIds.isEmpty()) {
            log.debug("本轮没有需要触发的提醒");
            return;
        }

        log.info(
                "开始处理到期提醒，candidateCount={}",
                reminderIds.size()
        );

        for (Long reminderId : reminderIds) {
            try {
                processor.process(reminderId, now);
            } catch (Exception exception) {
                // 单条失败不能阻止其他提醒继续处理。
                log.error(
                        "到期提醒处理失败，reminderId={}",
                        reminderId,
                        exception
                );
            }
        }
    }
}