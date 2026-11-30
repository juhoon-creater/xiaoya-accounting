package com.xiaoya.ai.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * AI财务助手聊天消息实体。
 */
@Data
public class AiChatMessage {

    /** 消息主键。 */
    private Long id;

    /** 消息所属会话。 */
    private Long sessionId;

    /** 消息所属用户。 */
    private Long userId;

    /** USER或ASSISTANT。 */
    private String role;

    /** 用户问题或AI回复。 */
    private String content;

    /** 本轮请求UUID。 */
    private String requestId;

    /** 本轮分析月份，保存为月份第一天。 */
    private LocalDate contextMonth;

    /** 本轮关联的存钱目标。 */
    private Long savingsGoalId;

    /** AI回答所依据的财务数据JSON。 */
    private String dataSnapshot;

    /** 生成AI回复使用的模型名称。 */
    private String modelName;

    /** 生成AI回复使用的提示词版本。 */
    private String promptVersion;

    /** 消息创建时间。 */
    private LocalDateTime createdAt;
}