package com.xiaoya.accounting.exception;

/**
 * 当前存钱目标状态不允许执行指定操作时抛出。
 */
public class SavingsGoalStatusConflictException extends RuntimeException {

    public SavingsGoalStatusConflictException(String message) {
        super(message);
    }
}