package com.xiaoya.ai.dto;

/**
 * 记账服务提供给 AI 服务的可用分类。
 *
 * @param id 分类 ID
 * @param name 分类名称
 * @param type 收支类型
 * @param system 是否为系统分类
 * @param active 是否启用
 * @param sortOrder 显示顺序
 */
public record InternalCategoryResponse(
        Long id,
        String name,
        String type,
        Boolean system,
        Boolean active,
        Integer sortOrder) {
}