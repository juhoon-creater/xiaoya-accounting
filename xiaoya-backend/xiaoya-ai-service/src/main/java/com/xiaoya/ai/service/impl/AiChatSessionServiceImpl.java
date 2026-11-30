package com.xiaoya.ai.service.impl;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.xiaoya.ai.dto.ChatSessionCreateRequest;
import com.xiaoya.ai.dto.ChatSessionPageQueryRequest;
import com.xiaoya.ai.dto.ChatSessionPageResponse;
import com.xiaoya.ai.dto.ChatSessionResponse;
import com.xiaoya.ai.entity.AiChatSession;
import com.xiaoya.ai.exception.AiChatSessionNotFoundException;
import com.xiaoya.ai.exception.AiRequestException;
import com.xiaoya.ai.mapper.AiChatSessionMapper;
import com.xiaoya.ai.service.AiChatSessionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.ZoneId;
import java.util.List;

/**
 * AI聊天会话业务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatSessionServiceImpl
        implements AiChatSessionService {

    /** 默认会话标题。 */
    private static final String DEFAULT_TITLE = "新对话";

    /** 接口时间统一使用中国时区。 */
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    /** AI聊天会话数据访问接口。 */
    private final AiChatSessionMapper chatSessionMapper;

    /**
     * 创建一个空聊天会话。
     *
     * 此时不调用大模型，也不创建聊天消息。
     */
    @Override
    @Transactional
    public ChatSessionResponse createSession(
            Long userId,
            ChatSessionCreateRequest request) {

        String title = normalizeTitle(request.getTitle());

        AiChatSession session = new AiChatSession();
        session.setUserId(userId);
        session.setTitle(title);

        if (chatSessionMapper.insert(session) != 1) {
            throw new IllegalStateException(
                    "创建AI聊天会话失败"
            );
        }

        /*
         * 重新查询数据库，取得数据库自动生成的时间字段。
         */
        AiChatSession saved =
                chatSessionMapper.selectByIdAndUserId(
                        session.getId(),
                        userId
                );

        if (saved == null) {
            throw new IllegalStateException(
                    "会话已创建但无法读取"
            );
        }

        log.info(
                "AI聊天会话创建成功，userId={}, sessionId={}",
                userId,
                saved.getId()
        );

        return toResponse(saved);
    }

    /**
     * 分页查询当前用户的聊天会话。
     */
    @Override
    public ChatSessionPageResponse listSessions(
            Long userId,
            ChatSessionPageQueryRequest request) {

        /*
         * startPage必须紧挨着需要分页的Mapper查询。
         */
        PageHelper.startPage(
                request.getPage(),
                request.getPageSize()
        );

        List<AiChatSession> sessions =
                chatSessionMapper.selectPageByUserId(userId);

        PageInfo<AiChatSession> pageInfo =
                new PageInfo<>(sessions);

        List<ChatSessionResponse> rows =
                sessions.stream()
                        .map(this::toResponse)
                        .toList();

        log.debug(
                "AI聊天会话分页查询完成，userId={}, page={}, pageSize={}, total={}",
                userId,
                request.getPage(),
                request.getPageSize(),
                pageInfo.getTotal()
        );

        return new ChatSessionPageResponse(
                pageInfo.getTotal(),
                request.getPage(),
                request.getPageSize(),
                rows
        );
    }

    /**
     * 查询并确认会话属于当前用户。
     */
    @Override
    public AiChatSession requireOwnedSession(
            Long userId,
            Long sessionId) {

        validateSessionId(sessionId);

        AiChatSession session =
                chatSessionMapper.selectByIdAndUserId(
                        sessionId,
                        userId
                );

        if (session == null) {
            log.warn(
                    "访问AI聊天会话失败，会话不存在或无权访问，userId={}, sessionId={}",
                    userId,
                    sessionId
            );

            throw new AiChatSessionNotFoundException();
        }

        return session;
    }

    /**
     * 删除当前用户的会话。
     *
     * 数据库外键会级联删除该会话的全部消息。
     */
    @Override
    @Transactional
    public void deleteSession(
            Long userId,
            Long sessionId) {

        validateSessionId(sessionId);

        int affectedRows =
                chatSessionMapper.deleteByIdAndUserId(
                        sessionId,
                        userId
                );

        if (affectedRows != 1) {
            log.warn(
                    "删除AI聊天会话失败，会话不存在或无权访问，userId={}, sessionId={}",
                    userId,
                    sessionId
            );

            throw new AiChatSessionNotFoundException();
        }

        log.info(
                "AI聊天会话删除成功，userId={}, sessionId={}",
                userId,
                sessionId
        );
    }

    /**
     * 整理并校验会话标题。
     */
    private String normalizeTitle(String title) {

        if (!StringUtils.hasText(title)) {
            return DEFAULT_TITLE;
        }

        String normalized = title.trim();

        if (normalized.length() > 100) {
            throw AiRequestException.invalidParameter(
                    "会话标题不能超过100个字符"
            );
        }

        return normalized;
    }

    /**
     * 校验会话ID。
     */
    private void validateSessionId(Long sessionId) {
        if (sessionId == null || sessionId <= 0) {
            throw AiRequestException.invalidParameter(
                    "sessionId必须大于0"
            );
        }
    }

    /**
     * 将数据库实体转换为接口响应。
     */
    private ChatSessionResponse toResponse(
            AiChatSession session) {

        return new ChatSessionResponse(
                session.getId(),
                session.getTitle(),
                session.getLastMessageAt()
                        .atZone(ZONE_ID)
                        .toOffsetDateTime(),
                session.getCreatedAt()
                        .atZone(ZONE_ID)
                        .toOffsetDateTime()
        );
    }
}