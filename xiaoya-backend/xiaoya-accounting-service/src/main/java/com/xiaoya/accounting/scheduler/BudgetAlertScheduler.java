package com.xiaoya.accounting.scheduler;

import com.xiaoya.accounting.service.BudgetAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定期检查本月分类预算使用情况。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BudgetAlertScheduler {

    private final BudgetAlertService budgetAlertService;

    /**
     * 按 Apollo 配置的频率扫描预算。
     */
    @Scheduled(
            cron = "${xiaoya.notification.budget-scan-cron:0 */5 * * * *}",
            zone = "Asia/Shanghai"
    )
    public void scanBudgetAlerts() {
        try {
            budgetAlertService.scanCurrentMonth();
        } catch (Exception exception) {
            // 定时任务异常只记录在服务端，不能导致调度线程停止。
            log.error("预算通知扫描失败", exception);
        }
    }
}