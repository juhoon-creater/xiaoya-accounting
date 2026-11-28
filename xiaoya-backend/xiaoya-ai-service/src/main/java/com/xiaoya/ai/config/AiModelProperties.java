package com.xiaoya.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 大模型调用配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "xiaoya.ai.model")
public class AiModelProperties {

    /** 是否使用本地模拟模型。 */
    private boolean mockEnabled = true;

    /** 大模型接口基础地址。 */
    private String baseUrl;

    /** 调用的模型名称。 */
    private String modelName = "mock-model";

    /** 大模型 API Key，只允许从环境变量读取。 */
    private String apiKey;

    /** 建立连接的最大等待时间。 */
    private Duration connectTimeout = Duration.ofSeconds(5);

    /** 等待模型返回结果的最大时间。 */
    private Duration readTimeout = Duration.ofSeconds(30);
}