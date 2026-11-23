package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.common.ApiResponse;
import com.xiaoya.accounting.dto.CategoryCreateRequest;
import com.xiaoya.accounting.dto.CategoryResponse;
import com.xiaoya.accounting.dto.CategoryUpdateRequest;
import com.xiaoya.accounting.entity.Category;
import com.xiaoya.accounting.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 分类接口控制器，负责接收分类相关的 HTTP 请求。
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryController {

    /**
     * 分类业务对象，由构造器注入。
     */
    private final CategoryService categoryService;
    /**
     * 查询当前用户可见的分类。
     *
     * @param userId Gateway验证Token后写入的当前用户ID
     * @param type 可选收支类型：EXPENSE或INCOME
     * @param includeInactive 是否包含当前用户已停用的分类
     * @return 系统分类和当前用户自己的分类
     */
    @GetMapping
    public ApiResponse<List<CategoryResponse>> listCategories(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(
                    value = "includeInactive",
                    defaultValue = "false"
            ) boolean includeInactive) {

        List<CategoryResponse> response = categoryService
                .listAvailable(userId, type, includeInactive)
                .stream()
                .map(this::toResponse)
                .toList();

        return ApiResponse.success(response);
    }
    /**
     * 创建当前用户的自定义分类。
     */
    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CategoryCreateRequest request) {

        Category category = categoryService.createCategory(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(toResponse(category)));
    }

    /**
     * 将分类实体转换成接口文档规定的响应结构。
     */
    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType(),
                Long.valueOf(0L).equals(category.getOwnerUserId()),
                category.getActive(),
                category.getSortOrder()
        );
    }
    /**
     * 修改当前用户拥有的自定义分类。
     */
    @PutMapping("/{categoryId}")
    public ApiResponse<CategoryResponse> updateCategory(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryUpdateRequest request) {

        Category category = categoryService.updateCategory(
                userId,
                categoryId,
                request
        );

        return ApiResponse.success(toResponse(category));
    }
    /**
     * 停用当前用户拥有的自定义分类。
     */
    @DeleteMapping("/{categoryId}")
    public ApiResponse<Void> deactivateCategory(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long categoryId) {

        categoryService.deactivateCategory(userId, categoryId);
        return ApiResponse.success(null);
    }
    }
