package com.xiaoya.accounting.exception;

/**
 * 通知不存在或不属于当前用户时抛出。
 */
public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException() {
        super("通知不存在或无权访问");
    }
}