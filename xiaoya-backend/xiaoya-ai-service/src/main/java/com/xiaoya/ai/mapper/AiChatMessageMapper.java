package com.xiaoya.ai.mapper;

import com.xiaoya.ai.entity.AiChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AI聊天消息数据访问接口。
 */
@Mapper
public interface AiChatMessageMapper {

    /**
     * 保存一条用户消息或AI回复，并回填自增ID。
     */
    int insert(AiChatMessage message);

    /**
     * 查询同一requestId对应的一轮消息。
     *
     * 正常结果应包含一条USER消息和一条ASSISTANT消息。
     */
    List<AiChatMessage> selectRoundByRequestId(
            @Param("userId") Long userId,
            @Param("requestId") String requestId
    );

    /**
     * 分页查询当前用户指定会话中的消息。
     */
    List<AiChatMessage> selectPageBySessionAndUser(
            @Param("sessionId") Long sessionId,
            @Param("userId") Long userId
    );

    /**
     * 查询会话最近的有限数量消息，并按正常聊天顺序返回。
     *
     * 这些消息用于提供给大模型作为上下文。
     */
    List<AiChatMessage> selectRecentMessages(
            @Param("sessionId") Long sessionId,
            @Param("userId") Long userId,
            @Param("limit") Integer limit
    );
}