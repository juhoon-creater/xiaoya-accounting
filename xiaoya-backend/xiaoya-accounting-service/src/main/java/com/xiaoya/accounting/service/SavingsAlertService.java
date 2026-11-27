package com.xiaoya.accounting.service;

/**
 * 存钱目标通知业务接口。
 */
public interface SavingsAlertService {

    /**
     * 检查存钱目标，并生成到期或进度落后通知。
     */
    void scanSavingsAlerts();
}