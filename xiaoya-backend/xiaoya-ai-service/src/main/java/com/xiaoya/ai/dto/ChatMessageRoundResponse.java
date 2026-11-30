package com.xiaoya.ai.dto;

/**
 * 一轮AI聊天响应。
 *
 * 一轮聊天由一条用户消息和一条AI回复组成。
 */
public record ChatMessageRoundResponse(
        Long sessionId,
        ChatMessageResponse userMessage,
        ChatMessageResponse assistantMessage
) {
}