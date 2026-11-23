package com.xiaoya.accounting.mapper;

import com.xiaoya.accounting.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CategoryMapper {
    /**
     * 查询系统分类和当前用户自己的分类。
     *
     * @param userId 当前登录用户 ID
     * @param type 收支类型；null 表示全部
     * @param includeInactive 是否包含当前用户已停用的分类
     * @return 按类型和显示顺序排列的分类
     */
    List<Category> selectAvailable(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("includeInactive") boolean includeInactive
    );
    /**
     * 查询当前用户可使用的启用分类。
     * 只允许系统分类或当前用户自己的自定义分类。
     */
    Category selectActiveAvailableById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );
    /**
     * 检查分类名称是否与系统分类或当前用户分类冲突。
     */
    long countNameConflict(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("name") String name
    );

    /**
     * 新增用户自定义分类，并回填数据库主键。
     */
    int insertCategory(Category category);
    /**
     * 查询当前用户拥有的自定义分类。
     * 系统分类和其他用户分类均不会返回。
     */
    Category selectOwnedById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );

    /**
     * 修改分类时检查系统分类或当前用户分类是否重名。
     */
    long countNameConflictForUpdate(
            @Param("userId") Long userId,
            @Param("type") String type,
            @Param("name") String name,
            @Param("excludeId") Long excludeId
    );

    /**
     * 查询当前用户是否已有账单使用指定分类。
     */
    long countBillsByCategory(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId
    );

    /**
     * 修改当前用户拥有的自定义分类。
     */
    int updateOwnedCategory(Category category);
    /**
     * 停用当前用户拥有的自定义分类。
     *
     * @param id 分类ID
     * @param userId 当前登录用户ID
     * @param updatedAt 更新时间
     * @return 实际更新的记录数
     */
    int deactivateOwnedCategory(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("updatedAt") LocalDateTime updatedAt
    );
    /**
     * 查询当前用户可见的分类，不限制启用状态。
     */
    Category selectAvailableById(
            @Param("id") Long id,
            @Param("userId") Long userId
    );
}

