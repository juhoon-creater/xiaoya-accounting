package com.xiaoya.ai.exception;

/**
 * 聊天会话不存在或不属于当前用户时抛出。
 */
public class AiChatSessionNotFoundException
        extends RuntimeException {

    public AiChatSessionNotFoundException() {
        super("AI聊天会话不存在或无权访问");
    }
}