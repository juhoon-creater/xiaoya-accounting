package com.xiaoya.accounting.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.entity.SavingsGoal;
import com.xiaoya.accounting.entity.SavingsRecord;
import com.xiaoya.accounting.exception.InsufficientSavingsBalanceException;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.exception.SavingsGoalNotFoundException;
import com.xiaoya.accounting.exception.SavingsGoalStatusConflictException;
import com.xiaoya.accounting.exception.SavingsRecordNotFoundException;
import com.xiaoya.accounting.mapper.SavingsGoalMapper;
import com.xiaoya.accounting.mapper.SavingsRecordMapper;
import com.xiaoya.accounting.service.SavingsGoalService;
import com.xiaoya.accounting.service.SavingsRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 存钱记录业务实现。
 *
 * 负责记录的增查改删、余额校验以及目标完成状态更新。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SavingsRecordServiceImpl implements SavingsRecordService {

    /** 日期和时间统一使用上海时区。 */
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");

    private final SavingsGoalMapper savingsGoalMapper;
    private final SavingsRecordMapper savingsRecordMapper;
    private final SavingsGoalService savingsGoalService;

    /**
     * 向进行中的目标新增存入或取出记录。
     */
    @Override
    @Transactional
    public SavingsRecordOperationResponse createRecord(
            Long userId,
            Long goalId,
            SavingsRecordRequest request) {

        SavingsGoal goal = savingsGoalMapper
                .selectByIdAndUserIdForUpdate(goalId, userId);

        if (goal == null) {
            log.warn(
                    "新增存钱记录失败，目标不存在或无权访问，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new SavingsGoalNotFoundException();
        }

        // 接口文档规定暂停、完成或已删除目标不能新增记录。
        if (goal.getDeletedAt() != null) {
            throw new SavingsGoalStatusConflictException(
                    "已删除目标不能新增存钱记录"
            );
        }

        if (!"ACTIVE".equals(goal.getStatus())) {
            throw new SavingsGoalStatusConflictException(
                    "只有进行中的目标才能新增存钱记录"
            );
        }

        validateRecordDate(goal, request.getRecordDate());

        BigDecimal amount = new BigDecimal(request.getAmount());
        BigDecimal currentSaved =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        BigDecimal balanceAfterOperation = currentSaved.add(
                signedAmount(request.getRecordType(), amount)
        );

        if (balanceAfterOperation.compareTo(BigDecimal.ZERO) < 0) {
            log.warn(
                    "新增取出记录失败，余额不足，userId={}, goalId={}",
                    userId,
                    goalId
            );
            throw new InsufficientSavingsBalanceException();
        }

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        SavingsRecord record = new SavingsRecord();
        record.setGoalId(goalId);
        record.setUserId(userId);
        record.setRecordType(request.getRecordType());
        record.setAmount(amount);
        record.setRecordDate(request.getRecordDate());
        record.setRemark(trimToNull(request.getRemark()));
        record.setCreatedAt(now);
        record.setUpdatedAt(now);

        if (savingsRecordMapper.insert(record) != 1) {
            throw new IllegalStateException("新增存钱记录失败");
        }

        BigDecimal savedAmount =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        synchronizeGoalStatus(goal, savedAmount);

        log.info(
                "存钱记录创建成功，userId={}, goalId={}, recordId={}, recordType={}",
                userId,
                goalId,
                record.getId(),
                record.getRecordType()
        );

        return new SavingsRecordOperationResponse(
                toRecordResponse(record),
                savingsGoalService.getGoal(userId, goalId)
        );
    }

    /**
     * 分页查询当前用户指定目标的记录。
     */
    @Override
    @Transactional(readOnly = true)
    public SavingsRecordPageResponse listRecords(
            Long userId,
            Long goalId,
            SavingsRecordPageQueryRequest request) {

        SavingsGoal goal =
                savingsGoalMapper.selectByIdAndUserId(goalId, userId);

        if (goal == null) {
            throw new SavingsGoalNotFoundException();
        }

        PageHelper.startPage(request.getPage(), request.getPageSize());

        List<SavingsRecord> records =
                savingsRecordMapper.selectPageByGoalAndUser(
                        goalId,
                        userId
                );

        PageInfo<SavingsRecord> pageInfo = new PageInfo<>(records);

        List<SavingsRecordResponse> rows = records.stream()
                .map(this::toRecordResponse)
                .toList();

        log.debug(
                "存钱记录分页查询完成，userId={}, goalId={}, page={}, total={}",
                userId,
                goalId,
                request.getPage(),
                pageInfo.getTotal()
        );

        return new SavingsRecordPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 修改一条记录，并重新校验修改后的目标余额。
     */
    @Override
    @Transactional
    public SavingsRecordOperationResponse updateRecord(
            Long userId,
            Long goalId,
            Long recordId,
            SavingsRecordRequest request) {

        SavingsGoal goal = savingsGoalMapper
                .selectByIdAndUserIdForUpdate(goalId, userId);

        if (goal == null || goal.getDeletedAt() != null) {
            throw new SavingsGoalNotFoundException();
        }

        SavingsRecord existing =
                savingsRecordMapper.selectByIdAndGoalAndUser(
                        recordId,
                        goalId,
                        userId
                );

        if (existing == null) {
            log.warn(
                    "修改存钱记录失败，记录不存在或无权访问，userId={}, goalId={}, recordId={}",
                    userId,
                    goalId,
                    recordId
            );
            throw new SavingsRecordNotFoundException();
        }

        validateRecordDate(goal, request.getRecordDate());

        BigDecimal currentSaved =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        // 先撤销旧记录对余额的影响，再加上修改后的记录。
        BigDecimal balanceWithoutOldRecord = currentSaved.subtract(
                signedAmount(
                        existing.getRecordType(),
                        existing.getAmount()
                )
        );

        BigDecimal newAmount = new BigDecimal(request.getAmount());

        BigDecimal balanceAfterUpdate = balanceWithoutOldRecord.add(
                signedAmount(request.getRecordType(), newAmount)
        );

        if (balanceAfterUpdate.compareTo(BigDecimal.ZERO) < 0) {
            log.warn(
                    "修改存钱记录失败，修改后余额不足，userId={}, goalId={}, recordId={}",
                    userId,
                    goalId,
                    recordId
            );
            throw new InsufficientSavingsBalanceException();
        }

        existing.setRecordType(request.getRecordType());
        existing.setAmount(newAmount);
        existing.setRecordDate(request.getRecordDate());
        existing.setRemark(trimToNull(request.getRemark()));
        existing.setUpdatedAt(LocalDateTime.now(ZONE_ID));

        if (savingsRecordMapper.updateByIdAndGoalAndUser(existing) != 1) {
            throw new SavingsRecordNotFoundException();
        }

        BigDecimal savedAmount =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        synchronizeGoalStatus(goal, savedAmount);

        SavingsRecord updated =
                savingsRecordMapper.selectByIdAndGoalAndUser(
                        recordId,
                        goalId,
                        userId
                );

        if (updated == null) {
            throw new IllegalStateException(
                    "记录已修改，但无法查询最新数据"
            );
        }

        log.info(
                "存钱记录修改成功，userId={}, goalId={}, recordId={}, recordType={}",
                userId,
                goalId,
                recordId,
                updated.getRecordType()
        );

        return new SavingsRecordOperationResponse(
                toRecordResponse(updated),
                savingsGoalService.getGoal(userId, goalId)
        );
    }

    /**
     * 删除错误记录，并返回重新计算后的目标。
     */
    @Override
    @Transactional
    public SavingsGoalResponse deleteRecord(
            Long userId,
            Long goalId,
            Long recordId) {

        SavingsGoal goal = savingsGoalMapper
                .selectByIdAndUserIdForUpdate(goalId, userId);

        if (goal == null || goal.getDeletedAt() != null) {
            throw new SavingsGoalNotFoundException();
        }

        SavingsRecord existing =
                savingsRecordMapper.selectByIdAndGoalAndUser(
                        recordId,
                        goalId,
                        userId
                );

        if (existing == null) {
            throw new SavingsRecordNotFoundException();
        }
// 先计算删除这条记录后的余额，防止删除存入记录后余额变成负数。
        BigDecimal currentSaved =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        BigDecimal balanceAfterDelete = currentSaved.subtract(
                signedAmount(
                        existing.getRecordType(),
                        existing.getAmount()
                )
        );

        if (balanceAfterDelete.compareTo(BigDecimal.ZERO) < 0) {
            log.warn(
                    "删除存钱记录失败，删除后余额将小于零，userId={}, goalId={}, recordId={}",
                    userId,
                    goalId,
                    recordId
            );
            throw new InsufficientSavingsBalanceException();
        }
        if (savingsRecordMapper.deleteByIdAndGoalAndUser(
                recordId,
                goalId,
                userId
        ) != 1) {
            throw new SavingsRecordNotFoundException();
        }

        BigDecimal savedAmount =
                savingsRecordMapper.sumSavedAmount(goalId, userId);

        synchronizeGoalStatus(goal, savedAmount);

        log.info(
                "存钱记录删除成功，userId={}, goalId={}, recordId={}",
                userId,
                goalId,
                recordId
        );

        return savingsGoalService.getGoal(userId, goalId);
    }

    /**
     * 当已存金额达到目标金额时，自动完成目标。
     *
     * 已完成目标不能恢复为其他状态，因此金额下降后仍保持完成。
     */
    private void synchronizeGoalStatus(
            SavingsGoal goal,
            BigDecimal savedAmount) {

        if (savedAmount.compareTo(goal.getTargetAmount()) < 0
                || "COMPLETED".equals(goal.getStatus())) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        goal.setStatus("COMPLETED");
        goal.setCompletedAt(now);
        goal.setUpdatedAt(now);

        if (savingsGoalMapper.updateByIdAndUserId(goal) != 1) {
            throw new IllegalStateException("更新存钱目标状态失败");
        }

        log.info(
                "存钱目标自动完成，userId={}, goalId={}",
                goal.getUserId(),
                goal.getId()
        );
    }

    /**
     * 校验记录日期不早于目标开始日期，也不晚于今天。
     */
    private void validateRecordDate(
            SavingsGoal goal,
            LocalDate recordDate) {

        if (recordDate.isBefore(goal.getStartDate())) {
            throw new InvalidParameterException(
                    "记录日期不能早于目标开始日期"
            );
        }

        if (recordDate.isAfter(LocalDate.now(ZONE_ID))) {
            throw new InvalidParameterException(
                    "记录日期不能晚于当前日期"
            );
        }
    }

    /**
     * 把记录金额转换为对余额的实际影响。
     */
    private BigDecimal signedAmount(
            String recordType,
            BigDecimal amount) {

        if ("DEPOSIT".equals(recordType)) {
            return amount;
        }

        return amount.negate();
    }

    /**
     * 将实体转换为接口文档规定的记录响应。
     */
    private SavingsRecordResponse toRecordResponse(
            SavingsRecord record) {

        return new SavingsRecordResponse(
                record.getId(),
                record.getGoalId(),
                record.getRecordType(),
                record.getAmount().toPlainString(),
                record.getRecordDate(),
                record.getRemark(),
                toOffsetDateTime(record.getCreatedAt()),
                toOffsetDateTime(record.getUpdatedAt())
        );
    }

    /**
     * 将数据库时间转换为带上海时区偏移的响应时间。
     */
    private OffsetDateTime toOffsetDateTime(
            LocalDateTime dateTime) {

        return dateTime == null
                ? null
                : dateTime.atZone(ZONE_ID).toOffsetDateTime();
    }

    /**
     * 空白备注统一保存为 null。
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}