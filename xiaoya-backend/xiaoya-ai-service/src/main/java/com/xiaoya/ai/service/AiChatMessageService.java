package com.xiaoya.ai.service;

import com.xiaoya.ai.dto.ChatMessagePageQueryRequest;
import com.xiaoya.ai.dto.ChatMessagePageResponse;
import com.xiaoya.ai.dto.ChatMessageRoundResponse;
import com.xiaoya.ai.dto.ChatMessageSendRequest;

/**
 * AI聊天消息业务接口。
 */
public interface AiChatMessageService {

    /**
     * 分页查询当前用户指定会话中的消息。
     */
    ChatMessagePageResponse listMessages(
            Long userId,
            Long sessionId,
            ChatMessagePageQueryRequest request
    );

    /**
     * 发送用户问题并生成AI回答。
     */
    ChatMessageRoundResponse sendMessage(
            Long userId,
            Long sessionId,
            ChatMessageSendRequest request
    );
}