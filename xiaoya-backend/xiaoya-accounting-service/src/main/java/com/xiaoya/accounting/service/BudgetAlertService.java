package com.xiaoya.accounting.service;

/**
 * 预算通知业务接口。
 */
public interface BudgetAlertService {

    /**
     * 检查当前月份的分类预算使用情况，
     * 并为达到预警线或已经超支的预算生成通知。
     */
    void scanCurrentMonth();
}