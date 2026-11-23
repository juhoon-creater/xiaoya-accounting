package com.xiaoya.accounting.exception;

/**
 * 自定义分类不存在或不属于当前用户。
 */
public class CategoryNotFoundException extends RuntimeException {

    public CategoryNotFoundException() {
        super("分类不存在或无权访问");
    }
}