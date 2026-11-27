package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.SavingsAlertQueryResult;
import com.xiaoya.accounting.entity.Notification;
import com.xiaoya.accounting.mapper.NotificationMapper;
import com.xiaoya.accounting.mapper.SavingsGoalMapper;
import com.xiaoya.accounting.service.SavingsAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * 存钱目标通知业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SavingsAlertServiceImpl
        implements SavingsAlertService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    private final SavingsGoalMapper savingsGoalMapper;
    private final NotificationMapper notificationMapper;

    /** 截止日前多少天开始提醒。 */
    @Value("${xiaoya.notification.savings-due-days:7}")
    private int dueDays;

    /** 金额进度与时间进度的最小预警差距。 */
    @Value("${xiaoya.notification.savings-behind-gap:0.10}")
    private BigDecimal behindGap;

    /**
     * 检查全部候选目标，并分别判断到期和进度落后。
     */
    @Override
    public void scanSavingsAlerts() {
        validateConfiguration();

        LocalDate today = LocalDate.now(ZONE_ID);
        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        List<SavingsAlertQueryResult> candidates =
                savingsGoalMapper.selectSavingsAlertCandidates();

        int createdCount = 0;

        for (SavingsAlertQueryResult candidate : candidates) {
            try {
                createdCount += createDueNotification(
                        candidate, today, now
                );
                createdCount += createBehindNotification(
                        candidate, today, now
                );
            } catch (Exception exception) {
                // 单个目标失败时，其他用户的目标继续处理。
                log.error(
                        "存钱目标通知处理失败，goalId={}",
                        candidate.getGoalId(),
                        exception
                );
            }
        }

        log.info(
                "存钱目标通知扫描完成，candidateCount={}, createdCount={}",
                candidates.size(),
                createdCount
        );
    }

    /**
     * 截止日期临近或已经过去时生成到期通知。
     */
    private int createDueNotification(
            SavingsAlertQueryResult candidate,
            LocalDate today,
            LocalDateTime now) {

        LocalDate latestDueDate = today.plusDays(dueDays);

        if (candidate.getTargetDate().isAfter(latestDueDate)) {
            return 0;
        }

        long remainingDays = ChronoUnit.DAYS.between(
                today,
                candidate.getTargetDate()
        );

        Notification notification = baseNotification(
                candidate,
                "SAVINGS_DUE",
                now
        );

        notification.setTitle(
                candidate.getTargetDate().isAfter(today)
                        ? candidate.getGoalName() + "即将到期"
                        : candidate.getGoalName() + "已到期"
        );

        String timeDescription;
        if (remainingDays > 0) {
            timeDescription = "距离截止日期还有 "
                    + remainingDays + " 天";
        } else if (remainingDays == 0) {
            timeDescription = "今天是目标截止日期";
        } else {
            timeDescription = "目标已经超过截止日期 "
                    + Math.abs(remainingDays) + " 天";
        }

        notification.setContent(
                timeDescription
                        + "，当前已存 "
                        + formatAmount(candidate.getSavedAmount())
                        + " 元，还需存入 "
                        + formatAmount(remainingAmount(candidate))
                        + " 元。"
        );

        // 同一个目标和截止日期只生成一次到期通知。
        notification.setBusinessKey(
                "SAVINGS_DUE:"
                        + candidate.getGoalId()
                        + ":"
                        + candidate.getTargetDate()
        );

        return notificationMapper.insertIfAbsent(notification);
    }

    /**
     * 金额进度明显落后于时间进度时生成通知。
     */
    private int createBehindNotification(
            SavingsAlertQueryResult candidate,
            LocalDate today,
            LocalDateTime now) {

        // 尚未开始或已经到期的目标不再判断“进度落后”。
        if (!today.isAfter(candidate.getStartDate())
                || !today.isBefore(candidate.getTargetDate())) {
            return 0;
        }

        long totalDays = ChronoUnit.DAYS.between(
                candidate.getStartDate(),
                candidate.getTargetDate()
        );
        long elapsedDays = ChronoUnit.DAYS.between(
                candidate.getStartDate(),
                today
        );

        BigDecimal timeRatio = BigDecimal.valueOf(elapsedDays)
                .divide(
                        BigDecimal.valueOf(totalDays),
                        4,
                        RoundingMode.HALF_UP
                );

        BigDecimal saved = candidate.getSavedAmount()
                .max(BigDecimal.ZERO);

        BigDecimal progressRatio = saved.divide(
                candidate.getTargetAmount(),
                4,
                RoundingMode.HALF_UP
        );

        BigDecimal gap = timeRatio.subtract(progressRatio);

        if (gap.compareTo(behindGap) < 0) {
            return 0;
        }

        Notification notification = baseNotification(
                candidate,
                "SAVINGS_BEHIND",
                now
        );

        notification.setTitle(
                candidate.getGoalName() + "存钱进度落后"
        );
        notification.setContent(
                "当前金额进度为 "
                        + formatPercentage(progressRatio)
                        + "，时间进度为 "
                        + formatPercentage(timeRatio)
                        + "，建议按计划增加存入金额。"
        );

        // 使用本周周一作为业务键，同一自然周最多提醒一次。
        LocalDate weekStart = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        );

        notification.setBusinessKey(
                "SAVINGS_BEHIND:"
                        + candidate.getGoalId()
                        + ":"
                        + weekStart
        );

        return notificationMapper.insertIfAbsent(notification);
    }

    /**
     * 构造两类通知共用的基础字段。
     */
    private Notification baseNotification(
            SavingsAlertQueryResult candidate,
            String notificationType,
            LocalDateTime now) {

        Notification notification = new Notification();
        notification.setUserId(candidate.getUserId());
        notification.setNotificationType(notificationType);
        notification.setRelatedType("SAVINGS_GOAL");
        notification.setRelatedId(candidate.getGoalId());
        notification.setRead(false);
        notification.setReadAt(null);
        notification.setCreatedAt(now);
        notification.setUpdatedAt(now);
        return notification;
    }

    private BigDecimal remainingAmount(
            SavingsAlertQueryResult candidate) {

        return candidate.getTargetAmount()
                .subtract(candidate.getSavedAmount())
                .max(BigDecimal.ZERO);
    }

    private String formatAmount(BigDecimal amount) {
        return amount.setScale(
                2,
                RoundingMode.HALF_UP
        ).toPlainString();
    }

    private String formatPercentage(BigDecimal ratio) {
        return ratio.multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .toPlainString()
                + "%";
    }

    /**
     * 拒绝明显错误的 Apollo 配置。
     */
    private void validateConfiguration() {
        if (dueDays < 0 || dueDays > 365) {
            throw new IllegalStateException(
                    "存钱目标到期提醒天数必须在 0 到 365 之间"
            );
        }

        if (behindGap.compareTo(BigDecimal.ZERO) <= 0
                || behindGap.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalStateException(
                    "存钱进度落后阈值必须大于 0 且小于 1"
            );
        }
    }
}