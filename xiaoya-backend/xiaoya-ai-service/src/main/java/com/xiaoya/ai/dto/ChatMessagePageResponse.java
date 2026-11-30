package com.xiaoya.ai.dto;

import java.util.List;

/**
 * AI聊天消息分页响应。
 */
public record ChatMessagePageResponse(
        Long total,
        Integer page,
        Integer pageSize,
        List<ChatMessageResponse> rows
) {
}