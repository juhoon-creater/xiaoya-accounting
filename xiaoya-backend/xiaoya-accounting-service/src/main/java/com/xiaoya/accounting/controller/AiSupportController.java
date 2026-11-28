package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.common.ApiResponse;
import com.xiaoya.accounting.dto.CategoryResponse;
import com.xiaoya.accounting.entity.Category;
import com.xiaoya.accounting.security.InternalRequestAuthorizer;
import com.xiaoya.accounting.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 为 AI 服务提供受保护的记账数据。
 */
@RestController
@RequestMapping("/internal/ai-support")
@RequiredArgsConstructor
public class AiSupportController {

    private final InternalRequestAuthorizer requestAuthorizer;
    private final CategoryService categoryService;

    /**
     * 查询当前用户可用于 AI 记账的分类。
     */
    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> listCategories(
            @RequestHeader(
                    value = "X-User-Id",
                    required = false
            ) String userIdHeader,
            @RequestHeader(
                    value = "X-Internal-Token",
                    required = false
            ) String internalToken,
            @RequestParam(
                    value = "type",
                    required = false
            ) String type) {

        Long userId = requestAuthorizer.authorize(
                userIdHeader,
                internalToken
        );

        List<CategoryResponse> categories = categoryService
                .listAvailable(userId, type, false)
                .stream()
                .map(this::toResponse)
                .toList();

        return ApiResponse.success(categories);
    }

    /**
     * 将分类实体转换为内部接口响应。
     */
    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getType(),
                Long.valueOf(0L).equals(
                        category.getOwnerUserId()
                ),
                category.getActive(),
                category.getSortOrder()
        );
    }
}