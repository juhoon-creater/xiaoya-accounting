package com.xiaoya.ai;

import com.xiaoya.ai.client.impl.MockLargeLanguageModelClient;
import com.xiaoya.ai.dto.ModelChatMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 模拟客户端单元测试。
 *
 * 不启动 Spring、Apollo、数据库和 Eureka，
 * 也不会连接真实百炼接口。
 */
class XiaoyaAiServiceApplicationTests {

    /**
     * 直接创建模拟大模型客户端。
     */
    private final MockLargeLanguageModelClient modelClient =
            new MockLargeLanguageModelClient();

    /**
     * 验证模拟模型能够返回账单草稿。
     */
    @Test
    void shouldGenerateMockBillDraft() {
        String result = modelClient.generate(
                "你是账单信息提取助手",
                "今天午饭花了30元"
        );

        assertFalse(result.isBlank());
        assertTrue(result.contains("\"transactionType\": \"EXPENSE\""));
        assertTrue(result.contains("\"amount\": \"30.00\""));
        assertTrue(result.contains("\"categoryName\": \"餐饮\""));
    }

    /**
     * 验证模拟模型能够返回财务助手回复。
     */
    @Test
    void shouldGenerateMockChatReply() {
        String result = modelClient.chat(
                "你是小芽财务助手",
                List.of(
                        new ModelChatMessage(
                                "user",
                                "我这个月怎样控制支出？"
                        )
                )
        );

        assertFalse(result.isBlank());
        assertTrue(result.contains("支出"));
        assertTrue(result.contains("预算"));
    }
}