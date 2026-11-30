package com.xiaoya.ai.dto;

import java.time.OffsetDateTime;

/**
 * AI聊天会话响应。
 */
public record ChatSessionResponse(
        Long id,
        String title,
        OffsetDateTime lastMessageAt,
        OffsetDateTime createdAt
) {
}