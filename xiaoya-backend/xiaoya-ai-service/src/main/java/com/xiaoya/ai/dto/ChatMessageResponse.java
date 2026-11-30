package com.xiaoya.ai.dto;

import java.time.OffsetDateTime;

/**
 * AI聊天消息响应。
 */
public record ChatMessageResponse(
        Long id,
        String role,
        String content,
        String contextMonth,
        Long savingsGoalId,
        OffsetDateTime createdAt
) {
}