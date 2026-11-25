package com.xiaoya.accounting.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.entity.SavingsGoal;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.exception.SavingsGoalNotFoundException;
import com.xiaoya.accounting.exception.SavingsGoalStatusConflictException;
import com.xiaoya.accounting.mapper.SavingsGoalMapper;
import com.xiaoya.accounting.mapper.SavingsRecordMapper;
import com.xiaoya.accounting.service.SavingsGoalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 存钱目标业务实现，负责目标管理和进度计算。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SavingsGoalServiceImpl implements SavingsGoalService {

    /** 业务日期和响应时间统一采用上海时区。 */
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");

    private final SavingsGoalMapper savingsGoalMapper;
    private final SavingsRecordMapper savingsRecordMapper;

    /**
     * 校验日期并创建初始状态为 ACTIVE 的目标。
     */
    @Override
    @Transactional
    public SavingsGoalResponse createGoal(
            Long userId,
            SavingsGoalCreateRequest request) {

        validateDates(request.getStartDate(), request.getTargetDate());

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        SavingsGoal goal = new SavingsGoal();
        goal.setUserId(userId);
        goal.setName(request.getName().trim());
        goal.setTargetAmount(new BigDecimal(request.getTargetAmount()));
        goal.setStartDate(request.getStartDate());
        goal.setTargetDate(request.getTargetDate());
        goal.setStatus("ACTIVE");
        goal.setRemark(trimToNull(request.getRemark()));
        goal.setCompletedAt(null);
        goal.setDeletedAt(null);
        goal.setCreatedAt(now);
        goal.setUpdatedAt(now);

        if (savingsGoalMapper.insert(goal) != 1) {
            throw new IllegalStateException("创建存钱目标失败");
        }

        SavingsGoal savedGoal =
                savingsGoalMapper.selectByIdAndUserId(goal.getId(), userId);

        if (savedGoal == null) {
            throw new IllegalStateException("目标已写入，但无法查询新增目标");
        }

        log.info(
                "存钱目标创建成功，userId={}, goalId={}",
                userId,
                savedGoal.getId()
        );

        return toResponse(savedGoal, BigDecimal.ZERO);
    }

    /**
     * 按状态分页查询目标，并计算每个目标的实时进度。
     */
    @Override
    @Transactional(readOnly = true)
    public SavingsGoalPageResponse listGoals(
            Long userId,
            SavingsGoalPageQueryRequest request) {

        PageHelper.startPage(request.getPage(), request.getPageSize());

        List<SavingsGoal> goals =
                savingsGoalMapper.selectPageByStatus(
                        userId,
                        request.getStatus()
                );

        // 必须在执行其他 Mapper 查询前取得分页总数。
        PageInfo<SavingsGoal> pageInfo = new PageInfo<>(goals);

        List<SavingsGoalResponse> rows = goals.stream()
                .map(goal -> toResponse(
                        goal,
                        savingsRecordMapper.sumSavedAmount(
                                goal.getId(),
                                userId
                        )
                ))
                .toList();

        log.debug(
                "存钱目标分页查询完成，userId={}, page={}, pageSize={}, total={}",
                userId,
                request.getPage(),
                request.getPageSize(),
                pageInfo.getTotal()
        );

        return new SavingsGoalPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 查询目标详情并计算实时进度。
     */
    @Override
    @Transactional(readOnly = true)
    public SavingsGoalResponse getGoal(Long userId, Long goalId) {
        SavingsGoal goal =
                savingsGoalMapper.selectByIdAndUserId(goalId, userId);

        if (goal == null) {
            log.warn(
                    "查询存钱目标失败，目标不存在或无权访问，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new SavingsGoalNotFoundException();
        }

        BigDecimal savedAmount =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        return toResponse(goal, savedAmount);
    }

    /**
     * 锁定并修改目标，防止与存入、取出操作发生并发冲突。
     */
    @Override
    @Transactional
    public SavingsGoalResponse updateGoal(
            Long userId,
            Long goalId,
            SavingsGoalUpdateRequest request) {

        validateDates(request.getStartDate(), request.getTargetDate());

        SavingsGoal existing =
                savingsGoalMapper.selectByIdAndUserIdForUpdate(
                        goalId,
                        userId
                );

        if (existing == null || existing.getDeletedAt() != null) {
            log.warn(
                    "修改存钱目标失败，目标不存在或无权访问，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new SavingsGoalNotFoundException();
        }

        BigDecimal savedAmount =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        BigDecimal targetAmount =
                new BigDecimal(request.getTargetAmount());

        if (targetAmount.compareTo(savedAmount) < 0) {
            log.warn(
                    "修改存钱目标失败，目标金额低于已存金额，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new InvalidParameterException(
                    "目标金额不能低于当前已存金额"
            );
        }

        if ("COMPLETED".equals(existing.getStatus())
                && !"COMPLETED".equals(request.getStatus())) {

            log.warn(
                    "修改存钱目标失败，已完成目标不能恢复，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new SavingsGoalStatusConflictException(
                    "已完成目标不能改回其他状态"
            );
        }

        if ("COMPLETED".equals(request.getStatus())
                && savedAmount.compareTo(targetAmount) < 0) {

            throw new SavingsGoalStatusConflictException(
                    "已存金额达到目标金额后才能完成目标"
            );
        }

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        // 即使请求为 ACTIVE 或 PAUSED，达到目标金额后也要自动完成。
        String finalStatus =
                savedAmount.compareTo(targetAmount) >= 0
                        ? "COMPLETED"
                        : request.getStatus();

        LocalDateTime completedAt = null;
        if ("COMPLETED".equals(finalStatus)) {
            completedAt = existing.getCompletedAt() == null
                    ? now
                    : existing.getCompletedAt();
        }

        existing.setName(request.getName().trim());
        existing.setTargetAmount(targetAmount);
        existing.setStartDate(request.getStartDate());
        existing.setTargetDate(request.getTargetDate());
        existing.setStatus(finalStatus);
        existing.setRemark(trimToNull(request.getRemark()));
        existing.setCompletedAt(completedAt);
        existing.setUpdatedAt(now);

        if (savingsGoalMapper.updateByIdAndUserId(existing) != 1) {
            throw new IllegalStateException("修改存钱目标失败");
        }

        SavingsGoal updated =
                savingsGoalMapper.selectByIdAndUserId(goalId, userId);

        if (updated == null) {
            throw new IllegalStateException("目标已修改，但无法查询最新数据");
        }

        log.info(
                "存钱目标修改成功，userId={}, goalId={}, status={}",
                userId,
                goalId,
                updated.getStatus()
        );

        return toResponse(updated, savedAmount);
    }

    /**
     * 软删除目标，并保留其存钱记录。
     */
    @Override
    @Transactional
    public void deleteGoal(Long userId, Long goalId) {
        SavingsGoal existing =
                savingsGoalMapper.selectByIdAndUserIdForUpdate(
                        goalId,
                        userId
                );

        // 接口文档规定重复删除按目标不存在处理。
        if (existing == null || existing.getDeletedAt() != null) {
            log.warn(
                    "删除存钱目标失败，目标不存在或已删除，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new SavingsGoalNotFoundException();
        }

        LocalDateTime deletedAt = LocalDateTime.now(ZONE_ID);

        if (savingsGoalMapper.softDeleteByIdAndUserId(
                goalId,
                userId,
                deletedAt
        ) != 1) {
            throw new SavingsGoalNotFoundException();
        }

        log.info(
                "存钱目标软删除成功，userId={}, goalId={}",
                userId,
                goalId
        );
    }

    /**
     * 把目标及记录汇总结果转换为接口文档规定的响应。
     */
    private SavingsGoalResponse toResponse(
            SavingsGoal goal,
            BigDecimal savedAmount) {

        BigDecimal saved = savedAmount == null
                ? BigDecimal.ZERO
                : savedAmount;

        BigDecimal remaining = goal.getTargetAmount()
                .subtract(saved)
                .max(BigDecimal.ZERO);

        BigDecimal progressRatio = saved.divide(
                goal.getTargetAmount(),
                4,
                RoundingMode.HALF_UP
        );

        LocalDate today = LocalDate.now(ZONE_ID);

        BigDecimal timeProgressRatio =
                calculateTimeProgress(
                        goal.getStartDate(),
                        goal.getTargetDate(),
                        today
                );

        BigDecimal weeklyAmount =
                calculateSuggestedAmount(
                        remaining,
                        today,
                        goal.getTargetDate(),
                        7
                );

        BigDecimal monthlyAmount =
                calculateSuggestedAmount(
                        remaining,
                        today,
                        goal.getTargetDate(),
                        30
                );

        return new SavingsGoalResponse(
                goal.getId(),
                goal.getName(),
                formatAmount(goal.getTargetAmount()),
                formatAmount(saved),
                formatAmount(remaining),
                formatRatio(progressRatio),
                formatRatio(timeProgressRatio),
                formatAmount(weeklyAmount),
                formatAmount(monthlyAmount),
                goal.getStartDate(),
                goal.getTargetDate(),
                goal.getStatus(),
                goal.getRemark(),
                toOffsetDateTime(goal.getCompletedAt()),
                toOffsetDateTime(goal.getCreatedAt()),
                toOffsetDateTime(goal.getUpdatedAt())
        );
    }

    /**
     * 计算已使用时间占整个目标周期的比例。
     */
    private BigDecimal calculateTimeProgress(
            LocalDate startDate,
            LocalDate targetDate,
            LocalDate today) {

        if (!today.isAfter(startDate)) {
            return BigDecimal.ZERO.setScale(4);
        }

        if (!today.isBefore(targetDate)) {
            return BigDecimal.ONE.setScale(4);
        }

        long totalDays = ChronoUnit.DAYS.between(startDate, targetDate);
        long elapsedDays = ChronoUnit.DAYS.between(startDate, today);

        return BigDecimal.valueOf(elapsedDays).divide(
                BigDecimal.valueOf(totalDays),
                4,
                RoundingMode.HALF_UP
        );
    }

    /**
     * 根据剩余金额和剩余天数计算建议存入金额。
     */
    private BigDecimal calculateSuggestedAmount(
            BigDecimal remaining,
            LocalDate today,
            LocalDate targetDate,
            int periodDays) {

        if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2);
        }

        long remainingDays = ChronoUnit.DAYS.between(today, targetDate);

        if (remainingDays <= 0) {
            return remaining.setScale(2, RoundingMode.CEILING);
        }

        long periods = (remainingDays + periodDays - 1) / periodDays;

        return remaining.divide(
                BigDecimal.valueOf(periods),
                2,
                RoundingMode.CEILING
        );
    }

    /**
     * 校验目标日期不得早于开始日期。
     */
    private void validateDates(
            LocalDate startDate,
            LocalDate targetDate) {

        if (targetDate.isBefore(startDate)) {
            throw new InvalidParameterException(
                    "目标日期不能早于开始日期"
            );
        }
    }

    /**
     * 将金额统一格式化为两位小数。
     */
    private String formatAmount(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 将比例统一格式化为四位小数。
     */
    private String formatRatio(BigDecimal ratio) {
        return ratio.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 将数据库本地时间转换为带上海时区偏移的响应时间。
     */
    private OffsetDateTime toOffsetDateTime(LocalDateTime dateTime) {
        return dateTime == null
                ? null
                : dateTime.atZone(ZONE_ID).toOffsetDateTime();
    }

    /**
     * 清理可选文本，空白字符串统一保存为 null。
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}