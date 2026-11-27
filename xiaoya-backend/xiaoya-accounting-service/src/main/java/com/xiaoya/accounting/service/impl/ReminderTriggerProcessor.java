package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.entity.Notification;
import com.xiaoya.accounting.entity.Reminder;
import com.xiaoya.accounting.mapper.NotificationMapper;
import com.xiaoya.accounting.mapper.ReminderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 负责在一个事务中处理一条到期提醒。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderTriggerProcessor {

    private final ReminderMapper reminderMapper;
    private final NotificationMapper notificationMapper;

    /**
     * 生成通知并推进提醒状态。
     *
     * 通知保存和提醒更新处于同一事务：
     * 任意一步失败，两步都会一起回滚。
     */
    @Transactional
    public void process(Long reminderId, LocalDateTime now) {
        Reminder reminder =
                reminderMapper.selectByIdForUpdate(reminderId);

        if (reminder == null) {
            log.debug("到期提醒已不存在，reminderId={}", reminderId);
            return;
        }

        // 锁定后重新检查，防止提醒在等待锁时被暂停或删除。
        if (!"ACTIVE".equals(reminder.getStatus())
                || reminder.getDeletedAt() != null) {
            log.debug(
                    "提醒当前不可触发，reminderId={}, status={}",
                    reminderId,
                    reminder.getStatus()
            );
            return;
        }

        LocalDateTime triggerAt = reminder.getNextDueDate()
                .minusDays(reminder.getRemindDaysBefore())
                .atTime(reminder.getRemindTime());

        // 防止候选提醒在等待数据库锁期间已被其他任务推进。
        if (triggerAt.isAfter(now)) {
            return;
        }

        LocalDate occurrenceDate = reminder.getNextDueDate();

        Notification notification = new Notification();
        notification.setUserId(reminder.getUserId());
        notification.setNotificationType("REMINDER");
        notification.setTitle(reminder.getTitle() + "提醒");
        notification.setContent(buildContent(reminder));
        notification.setRelatedType("REMINDER");
        notification.setRelatedId(reminder.getId());

        // 同一提醒的同一次到期使用相同业务键，防止重复消息。
        notification.setBusinessKey(
                "REMINDER:"
                        + reminder.getId()
                        + ":"
                        + occurrenceDate
        );

        notification.setRead(false);
        notification.setReadAt(null);
        notification.setCreatedAt(now);
        notification.setUpdatedAt(now);

        int inserted =
                notificationMapper.insertIfAbsent(notification);

        reminder.setLastTriggeredAt(now);
        reminder.setUpdatedAt(now);

        if ("NONE".equals(reminder.getRepeatType())) {
            // 一次性提醒触发后直接完成。
            reminder.setStatus("COMPLETED");
        } else {
            // 重复提醒触发后推进下一次到期日期。
            reminder.setNextDueDate(
                    calculateNextDueDate(
                            occurrenceDate,
                            reminder.getRepeatType()
                    )
            );
        }

        if (reminderMapper.updateByIdAndUserId(reminder) != 1) {
            throw new IllegalStateException("推进提醒状态失败");
        }

        log.info(
                "到期提醒处理完成，userId={}, reminderId={}, notificationCreated={}, repeatType={}, nextDueDate={}, status={}",
                reminder.getUserId(),
                reminder.getId(),
                inserted == 1,
                reminder.getRepeatType(),
                reminder.getNextDueDate(),
                reminder.getStatus()
        );
    }

    /**
     * 生成通知正文，不记录用户备注等隐私信息。
     */
    private String buildContent(Reminder reminder) {
        StringBuilder content = new StringBuilder();

        content.append(reminder.getTitle())
                .append("，到期日期为 ")
                .append(reminder.getNextDueDate());

        if (reminder.getAmount() != null) {
            content.append("，预计支出 ")
                    .append(
                            reminder.getAmount()
                                    .setScale(
                                            2,
                                            RoundingMode.HALF_UP
                                    )
                                    .toPlainString()
                    )
                    .append(" 元");
        }

        content.append("。");
        return content.toString();
    }

    /**
     * 根据重复周期计算下一次到期日期。
     */
    private LocalDate calculateNextDueDate(
            LocalDate currentDueDate,
            String repeatType) {

        return switch (repeatType) {
            case "WEEKLY" -> currentDueDate.plusWeeks(1);
            case "MONTHLY" -> currentDueDate.plusMonths(1);
            case "YEARLY" -> currentDueDate.plusYears(1);
            default -> throw new IllegalStateException(
                    "不支持的提醒重复周期: " + repeatType
            );
        };
    }
}