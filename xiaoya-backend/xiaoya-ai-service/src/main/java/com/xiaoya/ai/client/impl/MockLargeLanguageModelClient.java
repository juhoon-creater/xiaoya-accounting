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

        if (systemPrompt != null
                && systemPrompt.contains(
                "财务分析报告生成助手")) {

            return """
            {
              "analysisContent":
                "本月支出整体平稳，请继续关注预算使用和存钱进度。",
              "suggestions": [
                {
                  "type": "SPENDING_CONTROL",
                  "priority": "MEDIUM",
                  "content": "优先检查支出占比较高的分类"
                },
                {
                  "type": "SAVINGS_ADJUSTMENT",
                  "priority": "LOW",
                  "content": "按照当前建议金额持续存入"
                }
              ],
              "riskLevel": "LOW"
            }
            """;
        }

        return """
        {
          "transactionType": "EXPENSE",
          "categoryId": 1,
          "categoryName": "餐饮",
          "amount": "30.00",
          "transactionDate": "2026-11-28",
          "remark": "模拟账单",
          "mood": "平静",
          "confidence": "0.95",
          "warnings": []
        }
        """;
    }
}