package com.xiaoya.ai.service.impl;

import com.xiaoya.ai.entity.AiChatMessage;
import com.xiaoya.ai.exception.AiChatSessionNotFoundException;
import com.xiaoya.ai.mapper.AiChatMessageMapper;
import com.xiaoya.ai.mapper.AiChatSessionMapper;
import com.xiaoya.ai.service.AiChatMessagePersistenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI聊天消息事务保存实现。
 */
@Service
@RequiredArgsConstructor
public class AiChatMessagePersistenceServiceImpl
        implements AiChatMessagePersistenceService {

    private final AiChatMessageMapper chatMessageMapper;
    private final AiChatSessionMapper chatSessionMapper;

    /**
     * 原子保存一轮聊天。
     *
     * 任意一步失败，USER消息、ASSISTANT消息和会话更新时间
     * 都会一起回滚。
     */
    @Override
    @Transactional
    public List<AiChatMessage> saveRound(
            Long userId,
            Long sessionId,
            AiChatMessage userMessage,
            AiChatMessage assistantMessage,
            String generatedTitle,
            LocalDateTime messageTime) {

        if (chatMessageMapper.insert(userMessage) != 1) {
            throw new IllegalStateException(
                    "保存用户聊天消息失败"
            );
        }

        if (chatMessageMapper.insert(assistantMessage) != 1) {
            throw new IllegalStateException(
                    "保存AI聊天回复失败"
            );
        }

        if (chatSessionMapper.updateAfterMessage(
                sessionId,
                userId,
                generatedTitle,
                messageTime
        ) != 1) {
            throw new AiChatSessionNotFoundException();
        }

        List<AiChatMessage> savedMessages =
                chatMessageMapper.selectRoundByRequestId(
                        userId,
                        userMessage.getRequestId()
                );

        if (savedMessages.size() != 2) {
            throw new IllegalStateException(
                    "聊天消息已保存但无法读取完整轮次"
            );
        }

        return savedMessages;
    }
}