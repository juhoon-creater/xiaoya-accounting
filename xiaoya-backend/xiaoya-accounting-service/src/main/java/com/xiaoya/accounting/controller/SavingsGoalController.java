package com.xiaoya.accounting.controller;

import com.xiaoya.accounting.common.ApiResponse;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.service.SavingsGoalService;
import com.xiaoya.accounting.service.SavingsRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 存钱目标接口控制器，对应接口文档 9.1 至 9.5。
 */
@RestController
@RequestMapping("/savings/goals")
@RequiredArgsConstructor
public class SavingsGoalController {

    /** 存钱目标业务对象，由构造器注入。 */
    private final SavingsGoalService savingsGoalService;
    /** 存钱记录业务对象，由构造器注入。 */
    private final SavingsRecordService savingsRecordService;

    /**
     * 创建当前用户的存钱目标。
     */
    @PostMapping
    public ResponseEntity<ApiResponse<SavingsGoalResponse>> createGoal(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody SavingsGoalCreateRequest request) {

        SavingsGoalResponse response =
                savingsGoalService.createGoal(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    /**
     * 按状态分页查询当前用户的存钱目标。
     */
    @GetMapping
    public ApiResponse<SavingsGoalPageResponse> listGoals(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @ModelAttribute SavingsGoalPageQueryRequest request) {

        return ApiResponse.success(
                savingsGoalService.listGoals(userId, request)
        );
    }

    /**
     * 查询当前用户的一项存钱目标详情。
     */
    @GetMapping("/{goalId}")
    public ApiResponse<SavingsGoalResponse> getGoal(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId) {

        return ApiResponse.success(
                savingsGoalService.getGoal(userId, goalId)
        );
    }

    /**
     * 修改当前用户的一项存钱目标。
     */
    @PutMapping("/{goalId}")
    public ApiResponse<SavingsGoalResponse> updateGoal(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId,
            @Valid @RequestBody SavingsGoalUpdateRequest request) {

        return ApiResponse.success(
                savingsGoalService.updateGoal(userId, goalId, request)
        );
    }

    /**
     * 软删除当前用户的一项存钱目标。
     */
    @DeleteMapping("/{goalId}")
    public ApiResponse<Void> deleteGoal(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId) {

        savingsGoalService.deleteGoal(userId, goalId);
        return ApiResponse.success(null);
    }
    /**
     * 为指定存钱目标新增一条存入或取出记录。
     *
     * 对应接口文档 9.6。
     */
    @PostMapping("/{goalId}/records")
    public ResponseEntity<ApiResponse<SavingsRecordOperationResponse>> createRecord(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId,
            @Valid @RequestBody SavingsRecordRequest request) {

        SavingsRecordOperationResponse response =
                savingsRecordService.createRecord(
                        userId,
                        goalId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    /**
     * 分页查询指定存钱目标的存钱记录。
     *
     * 对应接口文档 9.7。
     */
    @GetMapping("/{goalId}/records")
    public ApiResponse<SavingsRecordPageResponse> listRecords(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId,
            @Valid @ModelAttribute SavingsRecordPageQueryRequest request) {

        return ApiResponse.success(
                savingsRecordService.listRecords(
                        userId,
                        goalId,
                        request
                )
        );
    }

    /**
     * 修改指定存钱目标下的一条存钱记录。
     *
     * 对应接口文档 9.8。
     */
    @PutMapping("/{goalId}/records/{recordId}")
    public ApiResponse<SavingsRecordOperationResponse> updateRecord(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId,
            @PathVariable Long recordId,
            @Valid @RequestBody SavingsRecordRequest request) {

        return ApiResponse.success(
                savingsRecordService.updateRecord(
                        userId,
                        goalId,
                        recordId,
                        request
                )
        );
    }

    /**
     * 删除指定存钱目标下的一条存钱记录。
     *
     * 对应接口文档 9.9。
     */
    @DeleteMapping("/{goalId}/records/{recordId}")
    public ApiResponse<SavingsGoalResponse> deleteRecord(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long goalId,
            @PathVariable Long recordId) {

        return ApiResponse.success(
                savingsRecordService.deleteRecord(
                        userId,
                        goalId,
                        recordId
                )
        );
    }
}