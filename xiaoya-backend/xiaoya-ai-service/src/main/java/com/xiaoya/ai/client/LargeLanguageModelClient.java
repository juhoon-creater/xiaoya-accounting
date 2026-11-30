package com.xiaoya.ai.client;

import com.xiaoya.ai.dto.ModelChatMessage;

import java.util.List;

/**
 * 大模型客户端统一接口。
 */
public interface LargeLanguageModelClient {

    /**
     * 根据系统提示词和单次用户输入调用模型。
     *
     * 智能记账和AI分析报告继续使用该方法。
     */
    String generate(
            String systemPrompt,
            String userPrompt
    );

    /**
     * 根据系统提示词和多轮历史消息调用模型。
     *
     * AI财务助手使用该方法。
     */
    String chat(
            String systemPrompt,
            List<ModelChatMessage> messages
    );
}