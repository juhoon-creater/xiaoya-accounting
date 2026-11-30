package com.xiaoya.ai.service;

import com.xiaoya.ai.entity.AiChatMessage;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI聊天消息事务保存服务。
 */
public interface AiChatMessagePersistenceService {

    /**
     * 在同一个事务中保存一轮完整聊天，
     * 并更新会话最近消息时间。
     */
    List<AiChatMessage> saveRound(
            Long userId,
            Long sessionId,
            AiChatMessage userMessage,
            AiChatMessage assistantMessage,
            String generatedTitle,
            LocalDateTime messageTime
    );
}