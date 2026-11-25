package com.xiaoya.accounting.exception;

/**
 * 存钱记录不存在或不属于当前用户时抛出。
 */
public class SavingsRecordNotFoundException extends RuntimeException {

    public SavingsRecordNotFoundException() {
        super("存钱记录不存在或无权访问");
    }
}