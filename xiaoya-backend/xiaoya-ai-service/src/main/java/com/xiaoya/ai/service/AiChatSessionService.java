package com.xiaoya.ai.service;

import com.xiaoya.ai.dto.ChatSessionCreateRequest;
import com.xiaoya.ai.dto.ChatSessionPageQueryRequest;
import com.xiaoya.ai.dto.ChatSessionPageResponse;
import com.xiaoya.ai.dto.ChatSessionResponse;
import com.xiaoya.ai.entity.AiChatSession;

/**
 * AI聊天会话业务接口。
 */
public interface AiChatSessionService {

    /**
     * 为当前用户创建聊天会话。
     */
    ChatSessionResponse createSession(
            Long userId,
            ChatSessionCreateRequest request
    );

    /**
     * 分页查询当前用户的聊天会话。
     */
    ChatSessionPageResponse listSessions(
            Long userId,
            ChatSessionPageQueryRequest request
    );

    /**
     * 查询并校验会话是否属于当前用户。
     *
     * 后续发送消息和查询历史消息时也会复用该方法。
     */
    AiChatSession requireOwnedSession(
            Long userId,
            Long sessionId
    );

    /**
     * 删除当前用户的聊天会话。
     */
    void deleteSession(
            Long userId,
            Long sessionId
    );
}