package com.xiaoya.ai.client.impl;

import com.xiaoya.ai.client.SpeechRecognitionClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 本地开发使用的模拟语音识别客户端。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.speech",
        name = "mock-enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MockSpeechRecognitionClient
        implements SpeechRecognitionClient {

    @Override
    public String transcribe(
            byte[] audioData,
            String fileName,
            String contentType) {

        log.debug(
                "使用模拟语音识别，audioSize={}",
                audioData.length
        );

        return "今天午饭花了30元，心情不错";
    }
}