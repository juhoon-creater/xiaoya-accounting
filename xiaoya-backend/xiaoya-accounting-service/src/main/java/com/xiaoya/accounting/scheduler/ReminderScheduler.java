package com.xiaoya.accounting.scheduler;
import com.xiaoya.accounting.service.ReminderTriggerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 定期扫描已经达到提醒时间的提醒规则。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {

    /** 提醒业务统一使用上海时区。 */
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    private final ReminderTriggerService reminderTriggerService;

    /**
     * 每分钟第 0 秒扫描一次到期提醒。
     */
    @Scheduled(
            cron = "0 * * * * *",
            zone = "Asia/Shanghai"
    )
    public void scanDueReminders() {
        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        log.debug("开始本轮到期提醒扫描，scanTime={}", now);

        reminderTriggerService.triggerDueReminders(now);
    }
}