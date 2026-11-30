package com.xiaoya.ai.dto;

/**
 * 发送给大模型的一条对话消息。
 *
 * role使用user或assistant，
 * content保存对应的消息内容。
 */
public record ModelChatMessage(
        String role,
        String content
) {
}