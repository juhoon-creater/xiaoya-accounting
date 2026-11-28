package com.xiaoya.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 百炼语音识别模型配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "xiaoya.ai.speech")
public class SpeechRecognitionProperties {

    /** 是否暂时使用模拟语音识别。 */
    private boolean mockEnabled = true;

    /** 百炼工作空间接口基础地址。 */
    private String baseUrl;

    /** 使用的语音识别模型。 */
    private String modelName =
            "qwen-audio-3.1-asr-flash";

    /** 百炼 API Key，只允许从环境变量读取。 */
    private String apiKey;

    /** 等待语音识别结果的最长时间。 */
    private Duration readTimeout =
            Duration.ofSeconds(60);
    /** 建立百炼网络连接的最长等待时间。 */
    private Duration connectTimeout =
            Duration.ofSeconds(5);
}