package com.xiaoya.accounting.exception;

/**
 * 取出操作会导致目标当前余额小于零时抛出。
 */
public class InsufficientSavingsBalanceException extends RuntimeException {

    public InsufficientSavingsBalanceException() {
        super("取出金额不能超过当前已存金额");
    }
}