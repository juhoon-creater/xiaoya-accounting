package com.xiaoya.accounting.exception;

/**
 * 提醒不存在或不属于当前用户时抛出。
 */
public class ReminderNotFoundException extends RuntimeException {

    public ReminderNotFoundException() {
        super("提醒不存在或无权访问");
    }
}