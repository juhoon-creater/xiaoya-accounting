package com.xiaoya.ai.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI财务助手聊天会话实体。
 */
@Data
public class AiChatSession {

    /** 会话主键。 */
    private Long id;

    /** 会话所属用户。 */
    private Long userId;

    /** 会话标题。 */
    private String title;

    /** 最近一条消息的时间。 */
    private LocalDateTime lastMessageAt;

    /** 会话创建时间。 */
    private LocalDateTime createdAt;

    /** 会话更新时间。 */
    private LocalDateTime updatedAt;
}