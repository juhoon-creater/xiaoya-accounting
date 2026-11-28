package com.xiaoya.ai.client.impl;

import com.xiaoya.ai.client.ReceiptOcrClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition
        .ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 本地开发使用的模拟小票OCR客户端。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.receipt",
        name = "mock-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MockReceiptOcrClient
        implements ReceiptOcrClient {

    /**
     * 返回固定的小票识别结果，
     * 用于先验证后端业务链路。
     */
    @Override
    public String recognize(
            byte[] imageData,
            String fileName,
            String contentType) {

        log.debug(
                "使用模拟小票OCR，imageSize={}",
                imageData.length
        );

        return """
                商家：小芽便利店
                总金额：36.50元
                消费时间：2026-11-28 12:30
                商品：午餐
                """;
    }
}