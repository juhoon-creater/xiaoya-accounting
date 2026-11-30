package com.xiaoya.ai.dto;

import java.util.List;

/**
 * AI聊天会话分页响应。
 */
public record ChatSessionPageResponse(
        Long total,
        Integer page,
        Integer pageSize,
        List<ChatSessionResponse> rows
) {
}