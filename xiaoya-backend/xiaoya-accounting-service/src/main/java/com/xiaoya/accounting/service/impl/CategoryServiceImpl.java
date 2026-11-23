package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.CategoryCreateRequest;
import com.xiaoya.accounting.dto.CategoryUpdateRequest;
import com.xiaoya.accounting.entity.Category;
import com.xiaoya.accounting.exception.CategoryNameConflictException;
import com.xiaoya.accounting.exception.CategoryNotFoundException;
import com.xiaoya.accounting.exception.CategoryTypeInUseException;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.mapper.CategoryMapper;
import com.xiaoya.accounting.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 分类业务实现类。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    /**
     * 分类数据访问对象，由构造器注入。
     */
    private final CategoryMapper categoryMapper;

    /**
     * 查询当前用户可见的分类，并校验可选的收支类型。
     */
    @Override
    public List<Category> listAvailable(
            Long userId,
            String type,
            boolean includeInactive) {

        // type 未提供时查询收入和支出分类；有值时必须符合接口枚举。
        if (type != null
                && !"EXPENSE".equals(type)
                && !"INCOME".equals(type)) {

            log.warn("分类查询失败：收支类型不合法，userId={}, type={}",
                    userId, type);

            throw new InvalidParameterException(
                    "type 只能是 EXPENSE 或 INCOME"
            );
        }

        List<Category> categories = categoryMapper.selectAvailable(
                userId,
                type,
                includeInactive
        );

        // 查询属于常规读取操作，使用 DEBUG 避免 INFO 日志过多。
        log.debug(
                "分类查询完成，userId={}, type={}, includeInactive={}, count={}",
                userId,
                type == null ? "ALL" : type,
                includeInactive,
                categories.size()
        );

        return categories;
    }
    /**
     * 创建用户自定义分类。
     */
    @Override
    @Transactional
    public Category createCategory(
            Long userId,
            CategoryCreateRequest request) {

        // 去除名称首尾空格，避免相同名称因为空格被当成不同分类。
        String name = request.getName().trim();
        String type = request.getType();

        // sortOrder未提供时按照接口文档使用默认值0。
        int sortOrder = request.getSortOrder() == null
                ? 0
                : request.getSortOrder();

        long conflictCount = categoryMapper.countNameConflict(
                userId,
                type,
                name
        );

        if (conflictCount > 0) {
            log.warn(
                    "创建分类失败：名称冲突，userId={}, type={}",
                    userId,
                    type
            );
            throw new CategoryNameConflictException();
        }

        LocalDateTime now = LocalDateTime.now();

        Category category = new Category();
        category.setOwnerUserId(userId);
        category.setName(name);
        category.setType(type);
        category.setSortOrder(sortOrder);
        category.setActive(true);
        category.setCreatedAt(now);
        category.setUpdatedAt(now);

        try {
            categoryMapper.insertCategory(category);
        } catch (DuplicateKeyException exception) {
            // 数据库唯一索引处理并发创建同名分类的情况。
            log.warn(
                    "创建分类失败：数据库检测到名称冲突，userId={}, type={}",
                    userId,
                    type
            );
            throw new CategoryNameConflictException();
        }

        log.info(
                "自定义分类创建成功，userId={}, categoryId={}, type={}",
                userId,
                category.getId(),
                category.getType()
        );

        return category;
    }
    /**
     * 修改当前用户的自定义分类。
     */
    @Override
    @Transactional
    public Category updateCategory(
            Long userId,
            Long categoryId,
            CategoryUpdateRequest request) {

        Category category = categoryMapper.selectOwnedById(
                categoryId,
                userId
        );

        // 系统分类、其他用户分类和不存在的分类统一返回404。
        if (category == null) {
            log.warn(
                    "修改分类失败：分类不存在或无权访问，userId={}, categoryId={}",
                    userId,
                    categoryId
            );
            throw new CategoryNotFoundException();
        }

        String name = request.getName().trim();
        String newType = request.getType();

        // 只有真正修改类型时才需要检查历史账单。
        if (!category.getType().equals(newType)) {
            long billCount = categoryMapper.countBillsByCategory(
                    userId,
                    categoryId
            );

            if (billCount > 0) {
                log.warn(
                        "修改分类失败：分类已被账单使用，userId={}, categoryId={}",
                        userId,
                        categoryId
                );
                throw new CategoryTypeInUseException();
            }
        }

        long conflictCount =
                categoryMapper.countNameConflictForUpdate(
                        userId,
                        newType,
                        name,
                        categoryId
                );

        if (conflictCount > 0) {
            log.warn(
                    "修改分类失败：名称冲突，userId={}, categoryId={}, type={}",
                    userId,
                    categoryId,
                    newType
            );
            throw new CategoryNameConflictException();
        }

        category.setName(name);
        category.setType(newType);
        category.setSortOrder(request.getSortOrder());
        category.setActive(request.getActive());
        category.setUpdatedAt(LocalDateTime.now());

        try {
            int affectedRows =
                    categoryMapper.updateOwnedCategory(category);

            if (affectedRows != 1) {
                throw new CategoryNotFoundException();
            }
        } catch (DuplicateKeyException exception) {
            log.warn(
                    "修改分类失败：数据库检测到名称冲突，userId={}, categoryId={}",
                    userId,
                    categoryId
            );
            throw new CategoryNameConflictException();
        }

        log.info(
                "自定义分类修改成功，userId={}, categoryId={}, type={}, active={}",
                userId,
                categoryId,
                category.getType(),
                category.getActive()
        );

        return category;
    }
    /**
     * 停用用户自定义分类。
     */
    @Override
    @Transactional
    public void deactivateCategory(
            Long userId,
            Long categoryId) {

        // 该查询只会返回当前用户自己的分类。
        Category category = categoryMapper.selectOwnedById(
                categoryId,
                userId
        );

        // 系统分类、其他用户分类和不存在的分类统一返回404。
        if (category == null) {
            log.warn(
                    "停用分类失败：分类不存在或无权访问，userId={}, categoryId={}",
                    userId,
                    categoryId
            );
            throw new CategoryNotFoundException();
        }

        // 已停用时直接成功，保证重复请求具有幂等性。
        if (Boolean.FALSE.equals(category.getActive())) {
            log.debug(
                    "分类已经停用，无需重复处理，userId={}, categoryId={}",
                    userId,
                    categoryId
            );
            return;
        }

        int affectedRows = categoryMapper.deactivateOwnedCategory(
                categoryId,
                userId,
                LocalDateTime.now()
        );

        // 并发重复停用时affectedRows可能为0，仍然视为成功。
        log.info(
                "自定义分类停用完成，userId={}, categoryId={}, affectedRows={}",
                userId,
                categoryId,
                affectedRows
        );
    }
}
