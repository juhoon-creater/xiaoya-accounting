package com.xiaoya.accounting.exception;

/**
 * 账单选择的分类无效、已停用、无权使用或类型不匹配。
 */
public class InvalidCategoryException extends RuntimeException {

    public InvalidCategoryException() {
        super("分类无效、已停用或类型不匹配");
    }
}