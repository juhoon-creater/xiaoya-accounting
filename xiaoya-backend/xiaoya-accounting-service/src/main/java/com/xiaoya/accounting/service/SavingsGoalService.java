package com.xiaoya.accounting.service;

import com.xiaoya.accounting.dto.SavingsGoalCreateRequest;
import com.xiaoya.accounting.dto.SavingsGoalPageQueryRequest;
import com.xiaoya.accounting.dto.SavingsGoalPageResponse;
import com.xiaoya.accounting.dto.SavingsGoalResponse;
import com.xiaoya.accounting.dto.SavingsGoalUpdateRequest;

/**
 * 存钱目标业务接口。
 */
public interface SavingsGoalService {

    /**
     * 为当前用户创建存钱目标。
     *
     * @param userId 当前登录用户 ID
     * @param request 创建目标的请求参数
     * @return 创建后的完整目标数据
     */
    SavingsGoalResponse createGoal(
            Long userId,
            SavingsGoalCreateRequest request
    );

    /**
     * 按状态分页查询当前用户的未删除目标。
     *
     * @param userId 当前登录用户 ID
     * @param request 状态筛选和分页参数
     * @return 分页目标数据
     */
    SavingsGoalPageResponse listGoals(
            Long userId,
            SavingsGoalPageQueryRequest request
    );

    /**
     * 查询当前用户的一项存钱目标详情。
     *
     * @param userId 当前登录用户 ID
     * @param goalId 目标 ID
     * @return 完整目标数据
     */
    SavingsGoalResponse getGoal(
            Long userId,
            Long goalId
    );

    /**
     * 修改当前用户的一项存钱目标。
     *
     * @param userId 当前登录用户 ID
     * @param goalId 目标 ID
     * @param request 修改后的目标数据
     * @return 修改后的完整目标数据
     */
    SavingsGoalResponse updateGoal(
            Long userId,
            Long goalId,
            SavingsGoalUpdateRequest request
    );

    /**
     * 软删除当前用户的一项存钱目标。
     *
     * @param userId 当前登录用户 ID
     * @param goalId 目标 ID
     */
    void deleteGoal(Long userId, Long goalId);
}