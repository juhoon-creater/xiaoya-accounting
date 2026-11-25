package com.xiaoya.accounting.exception;

/**
 * 存钱目标不存在或不属于当前用户时抛出。
 */
public class SavingsGoalNotFoundException extends RuntimeException {

    public SavingsGoalNotFoundException() {
        super("存钱目标不存在或无权访问");
    }
}