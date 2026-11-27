package com.xiaoya.accounting.service.impl;

import com.xiaoya.accounting.dto.BudgetAlertQueryResult;
import com.xiaoya.accounting.entity.Notification;
import com.xiaoya.accounting.mapper.BudgetMapper;
import com.xiaoya.accounting.mapper.NotificationMapper;
import com.xiaoya.accounting.service.BudgetAlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/**
 * 检查分类预算使用情况并生成预算通知。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BudgetAlertServiceImpl implements BudgetAlertService {

    /** 预算计算和通知时间统一使用上海时区。 */
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    private final BudgetMapper budgetMapper;
    private final NotificationMapper notificationMapper;

    /**
     * 预算预警阈值，由 Apollo 提供；未配置时默认 80%。
     */
    @Value("${xiaoya.notification.budget-warning-ratio:0.80}")
    private BigDecimal warningRatio;

    /**
     * 扫描当前月份的分类预算并生成通知。
     */
    @Override
    @Transactional
    public void scanCurrentMonth() {
        validateWarningRatio();

        YearMonth currentMonth =
                YearMonth.now(ZONE_ID);

        List<BudgetAlertQueryResult> candidates =
                budgetMapper.selectBudgetAlertCandidates(
                        currentMonth.atDay(1),
                        currentMonth.atDay(1),
                        currentMonth.plusMonths(1).atDay(1)
                );

        LocalDateTime now = LocalDateTime.now(ZONE_ID);
        int createdCount = 0;

        for (BudgetAlertQueryResult candidate : candidates) {
            BigDecimal usageRatio = candidate.getUsedAmount().divide(
                    candidate.getBudgetAmount(),
                    4,
                    RoundingMode.HALF_UP
            );

            String notificationType;

            if (usageRatio.compareTo(BigDecimal.ONE) > 0) {
                notificationType = "BUDGET_EXCEEDED";
            } else if (usageRatio.compareTo(warningRatio) >= 0) {
                notificationType = "BUDGET_WARNING";
            } else {
                // 使用率未达到警戒线，不生成通知。
                continue;
            }

            Notification notification =
                    buildNotification(
                            candidate,
                            usageRatio,
                            notificationType,
                            currentMonth,
                            now
                    );

            int inserted =
                    notificationMapper.insertIfAbsent(notification);

            if (inserted == 1) {
                createdCount++;
            }
        }

        log.info(
                "本月预算通知扫描完成，month={}, candidateCount={}, createdCount={}",
                currentMonth,
                candidates.size(),
                createdCount
        );
    }

    /**
     * 按通知类型构造预算预警或超支消息。
     */
    private Notification buildNotification(
            BudgetAlertQueryResult candidate,
            BigDecimal usageRatio,
            String notificationType,
            YearMonth month,
            LocalDateTime now) {

        Notification notification = new Notification();
        notification.setUserId(candidate.getUserId());
        notification.setNotificationType(notificationType);

        if ("BUDGET_EXCEEDED".equals(notificationType)) {
            notification.setTitle(
                    candidate.getCategoryName() + "预算已超支"
            );
        } else {
            notification.setTitle(
                    candidate.getCategoryName() + "预算即将用完"
            );
        }

        notification.setContent(
                buildContent(candidate, usageRatio)
        );
        notification.setRelatedType("CATEGORY_BUDGET");
        notification.setRelatedId(
                candidate.getCategoryBudgetId()
        );

        // 同一用户、月份、分类和通知类型只生成一次。
        notification.setBusinessKey(
                notificationType
                        + ":"
                        + month
                        + ":"
                        + candidate.getCategoryId()
        );

        notification.setRead(false);
        notification.setReadAt(null);
        notification.setCreatedAt(now);
        notification.setUpdatedAt(now);

        return notification;
    }

    /**
     * 生成不包含用户隐私信息的预算通知正文。
     */
    private String buildContent(
            BudgetAlertQueryResult candidate,
            BigDecimal usageRatio) {

        BigDecimal percentage = usageRatio
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);

        return candidate.getCategoryName()
                + "预算 "
                + formatAmount(candidate.getBudgetAmount())
                + " 元，已使用 "
                + formatAmount(candidate.getUsedAmount())
                + " 元，使用率 "
                + percentage.toPlainString()
                + "%。";
    }

    /**
     * 防止错误 Apollo 配置导致所有用户收到异常通知。
     */
    private void validateWarningRatio() {
        if (warningRatio.compareTo(BigDecimal.ZERO) <= 0
                || warningRatio.compareTo(BigDecimal.ONE) >= 0) {

            throw new IllegalStateException(
                    "预算预警阈值必须大于 0 且小于 1"
            );
        }
    }

    /** 金额统一保留两位小数。 */
    private String formatAmount(BigDecimal amount) {
        return amount.setScale(
                2,
                RoundingMode.HALF_UP
        ).toPlainString();
    }
}