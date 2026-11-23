package com.xiaoya.accounting.exception;

/**
 * 已经被账单使用的分类不允许修改收支类型。
 */
public class CategoryTypeInUseException extends RuntimeException {

    public CategoryTypeInUseException() {
        super("分类已被账单使用，不能修改收支类型");
    }
}