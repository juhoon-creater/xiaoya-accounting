package com.xiaoya.ai.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 服务调用其他内部服务时使用的配置。
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "xiaoya.internal-service")
public class InternalServiceProperties {

    /** 记账服务在 Eureka 中对应的服务地址。 */
    private String accountingBaseUrl =
            "http://xiaoya-accounting-service";

    /** 内部服务之间进行身份校验的令牌。 */
    private String token;
}