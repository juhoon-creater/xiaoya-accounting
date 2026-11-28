package com.xiaoya.ai.client;

import com.xiaoya.ai.dto.InternalCategoryResponse;

import java.util.List;

/**
 * AI 服务调用记账服务内部接口的统一入口。
 */
public interface AccountingInternalClient {

    /**
     * 查询当前用户可以用于 AI 记账的分类。
     *
     * @param userId 当前用户 ID
     * @param type 收支类型；null 表示查询全部
     * @return 当前用户可用分类
     */
    List<InternalCategoryResponse> listCategories(
            Long userId,
            String type
    );
}