package com.xiaoya.accounting.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.accounting.dto.*;
import com.xiaoya.accounting.entity.Reminder;
import com.xiaoya.accounting.exception.InvalidParameterException;
import com.xiaoya.accounting.exception.ReminderNotFoundException;
import com.xiaoya.accounting.mapper.ReminderMapper;
import com.xiaoya.accounting.service.ReminderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * 提醒设置业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderServiceImpl implements ReminderService {

    /** 业务时间和响应时间统一使用上海时区。 */
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");

    private final ReminderMapper reminderMapper;

    /**
     * 创建初始状态为 ACTIVE 的提醒。
     */
    @Override
    @Transactional
    public ReminderResponse createReminder(
            Long userId,
            ReminderCreateRequest request) {

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        Reminder reminder = new Reminder();
        reminder.setUserId(userId);
        reminder.setReminderType(request.getReminderType());
        reminder.setTitle(request.getTitle().trim());
        reminder.setAmount(parseAmount(request.getAmount()));
        reminder.setNextDueDate(request.getNextDueDate());
        reminder.setRemindDaysBefore(request.getRemindDaysBefore());
        reminder.setRemindTime(request.getRemindTime());
        reminder.setRepeatType(request.getRepeatType());
        reminder.setStatus("ACTIVE");
        reminder.setRemark(trimToNull(request.getRemark()));
        reminder.setLastTriggeredAt(null);
        reminder.setDeletedAt(null);
        reminder.setCreatedAt(now);
        reminder.setUpdatedAt(now);

        if (reminderMapper.insert(reminder) != 1) {
            throw new IllegalStateException("创建提醒失败");
        }

        Reminder saved = reminderMapper.selectByIdAndUserId(
                reminder.getId(),
                userId
        );

        if (saved == null) {
            throw new IllegalStateException(
                    "提醒已写入，但无法查询新增提醒"
            );
        }

        log.info(
                "提醒创建成功，userId={}, reminderId={}, reminderType={}",
                userId,
                saved.getId(),
                saved.getReminderType()
        );

        return toResponse(saved);
    }

    /**
     * 根据状态和提醒类型分页查询。
     */
    @Override
    @Transactional(readOnly = true)
    public ReminderPageResponse listReminders(
            Long userId,
            ReminderPageQueryRequest request) {

        PageHelper.startPage(request.getPage(), request.getPageSize());

        List<Reminder> reminders =
                reminderMapper.selectPageByCondition(
                        userId,
                        request.getStatus(),
                        request.getReminderType()
                );

        PageInfo<Reminder> pageInfo = new PageInfo<>(reminders);

        List<ReminderResponse> rows = reminders.stream()
                .map(this::toResponse)
                .toList();

        log.debug(
                "提醒分页查询完成，userId={}, page={}, pageSize={}, total={}",
                userId,
                request.getPage(),
                request.getPageSize(),
                pageInfo.getTotal()
        );

        return new ReminderPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 查询当前用户的一项提醒详情。
     */
    @Override
    @Transactional(readOnly = true)
    public ReminderResponse getReminder(
            Long userId,
            Long reminderId) {

        Reminder reminder =
                reminderMapper.selectByIdAndUserId(
                        reminderId,
                        userId
                );

        if (reminder == null) {
            log.warn(
                    "查询提醒失败，提醒不存在或无权访问，userId={}, reminderId={}",
                    userId,
                    reminderId
            );
            throw new ReminderNotFoundException();
        }

        return toResponse(reminder);
    }

    /**
     * 锁定并修改当前用户的提醒。
     */
    @Override
    @Transactional
    public ReminderResponse updateReminder(
            Long userId,
            Long reminderId,
            ReminderUpdateRequest request) {

        Reminder existing =
                reminderMapper.selectByIdAndUserIdForUpdate(
                        reminderId,
                        userId
                );

        if (existing == null) {
            log.warn(
                    "修改提醒失败，提醒不存在或无权访问，userId={}, reminderId={}",
                    userId,
                    reminderId
            );
            throw new ReminderNotFoundException();
        }

        // 接口文档规定：已完成的一次性提醒不能重新激活。
        if ("COMPLETED".equals(existing.getStatus())
                && "NONE".equals(existing.getRepeatType())
                && "ACTIVE".equals(request.getStatus())) {

            log.warn(
                    "修改提醒失败，已完成的一次性提醒不能重新激活，userId={}, reminderId={}",
                    userId,
                    reminderId
            );
            throw new InvalidParameterException(
                    "已完成的一次性提醒不能重新激活"
            );
        }

        existing.setReminderType(request.getReminderType());
        existing.setTitle(request.getTitle().trim());
        existing.setAmount(parseAmount(request.getAmount()));
        existing.setNextDueDate(request.getNextDueDate());
        existing.setRemindDaysBefore(request.getRemindDaysBefore());
        existing.setRemindTime(request.getRemindTime());
        existing.setRepeatType(request.getRepeatType());
        existing.setStatus(request.getStatus());
        existing.setRemark(trimToNull(request.getRemark()));
        existing.setUpdatedAt(LocalDateTime.now(ZONE_ID));

        if (reminderMapper.updateByIdAndUserId(existing) != 1) {
            throw new ReminderNotFoundException();
        }

        Reminder updated =
                reminderMapper.selectByIdAndUserId(
                        reminderId,
                        userId
                );

        if (updated == null) {
            throw new IllegalStateException(
                    "提醒已修改，但无法查询最新数据"
            );
        }

        log.info(
                "提醒修改成功，userId={}, reminderId={}, status={}",
                userId,
                reminderId,
                updated.getStatus()
        );

        return toResponse(updated);
    }

    /**
     * 软删除当前用户的提醒。
     */
    @Override
    @Transactional
    public void deleteReminder(Long userId, Long reminderId) {
        Reminder existing =
                reminderMapper.selectByIdAndUserIdForUpdate(
                        reminderId,
                        userId
                );

        if (existing == null) {
            log.warn(
                    "删除提醒失败，提醒不存在或无权访问，userId={}, reminderId={}",
                    userId,
                    reminderId
            );
            throw new ReminderNotFoundException();
        }

        LocalDateTime deletedAt = LocalDateTime.now(ZONE_ID);

        if (reminderMapper.softDeleteByIdAndUserId(
                reminderId,
                userId,
                deletedAt
        ) != 1) {
            throw new ReminderNotFoundException();
        }

        log.info(
                "提醒软删除成功，userId={}, reminderId={}",
                userId,
                reminderId
        );
    }

    /**
     * 将提醒实体转换成接口文档规定的响应对象。
     */
    private ReminderResponse toResponse(Reminder reminder) {
        return new ReminderResponse(
                reminder.getId(),
                reminder.getReminderType(),
                reminder.getTitle(),
                formatAmount(reminder.getAmount()),
                reminder.getNextDueDate(),
                reminder.getRemindDaysBefore(),
                reminder.getRemindTime(),
                reminder.getRepeatType(),
                reminder.getStatus(),
                reminder.getRemark(),
                toOffsetDateTime(reminder.getLastTriggeredAt()),
                toOffsetDateTime(reminder.getCreatedAt()),
                toOffsetDateTime(reminder.getUpdatedAt())
        );
    }

    /**
     * 将可选金额字符串转换为 BigDecimal。
     */
    private BigDecimal parseAmount(String amount) {
        return amount == null ? null : new BigDecimal(amount);
    }

    /**
     * 金额统一返回两位小数；没有金额时返回 null。
     */
    private String formatAmount(BigDecimal amount) {
        return amount == null
                ? null
                : amount.setScale(2, RoundingMode.HALF_UP)
                .toPlainString();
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