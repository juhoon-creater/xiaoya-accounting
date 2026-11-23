package com.xiaoya.accounting.exception;

/**
 * 用户创建或修改的分类名称与已有分类冲突。
 */
public class CategoryNameConflictException extends RuntimeException {

    public CategoryNameConflictException() {
        super("同一收支类型下已存在同名分类");
    }
}