package com.xiaoya.ai.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * 配置 AI 服务调用其他微服务使用的 HTTP 客户端。
 */
@Configuration
public class RestClientConfig {

    /**
     * 创建支持 Eureka 服务名解析和负载均衡的客户端构建器。
     *
     * @return 支持服务发现的 RestClient 构建器
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}