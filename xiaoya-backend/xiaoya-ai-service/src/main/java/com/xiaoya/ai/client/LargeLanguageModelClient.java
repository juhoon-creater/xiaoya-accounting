package com.xiaoya.ai.client;

/**
 * 大模型客户端统一接口。
 */
public interface LargeLanguageModelClient {

    /**
     * 根据提示词调用模型并返回生成内容。
     *
     * @param systemPrompt 系统提示词
     * @param userPrompt 用户输入
     * @return 模型生成的原始文本
     */
    String generate(String systemPrompt, String userPrompt);
}