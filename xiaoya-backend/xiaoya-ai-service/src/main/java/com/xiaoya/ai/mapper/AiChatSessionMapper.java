package com.xiaoya.ai.mapper;

import com.xiaoya.ai.entity.AiChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI聊天会话数据访问接口。
 */
@Mapper
public interface AiChatSessionMapper {

    /**
     * 新建会话并回填自增ID。
     */
    int insert(AiChatSession session);

    /**
     * 查询当前用户的一项会话。
     */
    AiChatSession selectByIdAndUserId(
            @Param("sessionId") Long sessionId,
            @Param("userId") Long userId
    );

    /**
     * 按最近消息时间查询当前用户的会话。
     *
     * 分页由PageHelper完成。
     */
    List<AiChatSession> selectPageByUserId(
            @Param("userId") Long userId
    );

    /**
     * 一轮聊天成功后更新最近消息时间。
     *
     * 标题仍为“新对话”时，同时使用第一条用户消息生成标题。
     */
    int updateAfterMessage(
            @Param("sessionId") Long sessionId,
            @Param("userId") Long userId,
            @Param("generatedTitle") String generatedTitle,
            @Param("lastMessageAt") LocalDateTime lastMessageAt
    );

    /**
     * 物理删除当前用户的一项会话。
     *
     * 数据库会级联删除该会话的所有消息。
     */
    int deleteByIdAndUserId(
            @Param("sessionId") Long sessionId,
            @Param("userId") Long userId
    );
}