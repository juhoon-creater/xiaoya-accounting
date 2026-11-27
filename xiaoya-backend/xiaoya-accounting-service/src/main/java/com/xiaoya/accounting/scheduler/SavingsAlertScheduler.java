package com.xiaoya.accounting.scheduler;

import com.xiaoya.accounting.service.SavingsAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定期检查存钱目标的到期时间和完成进度。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SavingsAlertScheduler {

    private final SavingsAlertService savingsAlertService;

    /**
     * 按 Apollo 配置的时间执行存钱目标检查。
     */
    @Scheduled(
            cron = "${xiaoya.notification.savings-scan-cron:0 0 8 * * *}",
            zone = "Asia/Shanghai"
    )
    public void scanSavingsAlerts() {
        try {
            savingsAlertService.scanSavingsAlerts();
        } catch (Exception exception) {
            // 防止一次异常导致后续定时扫描停止。
            log.error("存钱目标通知扫描失败", exception);
        }
    }
}