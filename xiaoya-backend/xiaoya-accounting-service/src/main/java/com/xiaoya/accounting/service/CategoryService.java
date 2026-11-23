package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.CategoryCreateRequest;
import com.xiaoya.accounting.dto.CategoryUpdateRequest;
import com.xiaoya.accounting.entity.Category;

import java.util.List;

/**
 * 分类业务接口。
 */
public interface CategoryService {
    /**
     * 查询当前用户可见的系统分类和自定义分类。
     *
     * @param userId 当前登录用户 ID
     * @param type 收支类型；null 表示全部
     * @param includeInactive 是否包含自己的已停用分类
     * @return 当前用户可见的分类列表
     */
    List<Category> listAvailable(
            Long userId,
            String type,
            boolean includeInactive
    );
    /**
     * 创建当前用户的自定义分类。
     *
     * @param userId 当前登录用户 ID
     * @param request 分类名称、类型和显示顺序
     * @return 创建完成的分类
     */
    Category createCategory(
            Long userId,
            CategoryCreateRequest request
    );
    /**
     * 修改当前用户拥有的自定义分类。
     */
    Category updateCategory(
            Long userId,
            Long categoryId,
            CategoryUpdateRequest request
    );
    /**
     * 停用当前用户拥有的自定义分类。
     * 重复停用保持幂等。
     *
     * @param userId 当前登录用户ID
     * @param categoryId 分类ID
     */
    void deactivateCategory(Long userId, Long categoryId);
}
