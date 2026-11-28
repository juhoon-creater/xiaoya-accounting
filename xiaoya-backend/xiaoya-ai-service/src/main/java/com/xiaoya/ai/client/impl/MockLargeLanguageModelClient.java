package com.xiaoya.ai.client.impl;

import com.xiaoya.ai.client.LargeLanguageModelClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 本地开发和自动测试使用的模拟模型客户端。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.model",
        name = "mock-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MockLargeLanguageModelClient
        implements LargeLanguageModelClient {

    /**
     * 返回固定的模拟响应，不访问真实模型平台。
     */
    @Override
    public String generate(String systemPrompt, String userPrompt) {
        log.debug(
                "使用模拟模型，systemPromptLength={}, userPromptLength={}",
                systemPrompt == null ? 0 : systemPrompt.length(),
                userPrompt == null ? 0 : userPrompt.length()
        );

        return """
                {
                  "status": "mock",
                  "message": "模拟模型调用成功"
                }
                """;
    }
}