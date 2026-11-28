package com.xiaoya.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 小票OCR模型配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "xiaoya.ai.receipt")
public class ReceiptOcrProperties {

    /** 是否使用本地模拟OCR。 */
    private boolean mockEnabled = true;

    /** 百炼工作空间接口基础地址。 */
    private String baseUrl;

    /** 小票图片识别模型名称。 */
    private String modelName = "qwen-vl-ocr";

    /** API Key只允许从环境变量读取。 */
    private String apiKey;

    /** 建立网络连接的最长等待时间。 */
    private Duration connectTimeout =
            Duration.ofSeconds(5);

    /** 等待图片识别结果的最长时间。 */
    private Duration readTimeout =
            Duration.ofSeconds(60);
}