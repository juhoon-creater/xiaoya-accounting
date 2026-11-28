package com.xiaoya.ai.client.impl;

import com.xiaoya.ai.client.LargeLanguageModelClient;
import com.xiaoya.ai.config.AiModelProperties;
import com.xiaoya.ai.exception.AiModelException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.util.List;

/**
 * 通过百炼 OpenAI 兼容接口调用通义千问。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.model",
        name = "mock-enabled",
        havingValue = "false"
)
public class DashScopeLargeLanguageModelClient
        implements LargeLanguageModelClient {

    /** 用于发送 HTTPS 请求的 Spring 客户端。 */
    private final RestClient restClient;

    /** 百炼聊天接口的完整地址。 */
    private final String chatCompletionsUrl;

    /** 当前使用的模型名称。 */
    private final String modelName;

    /**
     * 根据 Apollo 和环境变量创建真实模型客户端。
     */
    public DashScopeLargeLanguageModelClient(
            AiModelProperties properties) {

        validateProperties(properties);

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .defaultHeader(
                        "Authorization",
                        "Bearer " + properties.getApiKey()
                )
                .defaultHeader(
                        "Content-Type",
                        MediaType.APPLICATION_JSON_VALUE
                )
                .build();

        this.chatCompletionsUrl =
                removeTrailingSlash(properties.getBaseUrl())
                        + "/chat/completions";
        this.modelName = properties.getModelName();
    }

    /**
     * 把系统提示词和用户输入发送给通义千问。
     */
    @Override
    public String generate(
            String systemPrompt,
            String userPrompt) {

        ChatCompletionRequest request =
                new ChatCompletionRequest(
                        modelName,
                        List.of(
                                new ChatMessage(
                                        "system",
                                        systemPrompt
                                ),
                                new ChatMessage(
                                        "user",
                                        userPrompt
                                )
                        ),
                        0.1
                );

        try {
            ChatCompletionResponse response = restClient
                    .post()
                    .uri(chatCompletionsUrl)
                    .body(request)
                    .retrieve()
                    .body(ChatCompletionResponse.class);

            return extractContent(response);
        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();

            log.warn(
                    "模型平台返回错误状态，status={}",
                    statusCode
            );

            if (statusCode
                    == HttpStatus.TOO_MANY_REQUESTS.value()) {
                throw AiModelException.requestLimited();
            }

            throw AiModelException.serviceUnavailable(exception);
        } catch (RestClientException exception) {
            log.error(
                    "连接模型平台失败，exceptionType={}",
                    exception.getClass().getSimpleName()
            );
            throw AiModelException.serviceUnavailable(exception);
        }
    }

    /**
     * 从百炼响应中取得模型生成的文字。
     */
    private String extractContent(
            ChatCompletionResponse response) {

        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices().getFirst().message() == null
                || !StringUtils.hasText(
                response.choices()
                        .getFirst()
                        .message()
                        .content())) {
            throw AiModelException.responseInvalid(
                    "AI返回内容为空或格式不正确"
            );
        }

        return response.choices()
                .getFirst()
                .message()
                .content();
    }

    /**
     * 在服务启动时检查真实模型必需配置。
     */
    private void validateProperties(
            AiModelProperties properties) {

        if (!StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException(
                    "AI模型 base-url 未配置"
            );
        }

        if (!StringUtils.hasText(properties.getModelName())) {
            throw new IllegalStateException(
                    "AI模型 model-name 未配置"
            );
        }

        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new IllegalStateException(
                    "环境变量 XIAOYA_AI_API_KEY 未配置"
            );
        }
    }

    /**
     * 删除地址末尾的斜杠，避免拼接成双斜杠。
     */
    private String removeTrailingSlash(String value) {
        String result = value.trim();

        while (result.endsWith("/")) {
            result = result.substring(
                    0,
                    result.length() - 1
            );
        }

        return result;
    }

    /**
     * 发送给百炼的请求结构。
     */
    private record ChatCompletionRequest(
            String model,
            List<ChatMessage> messages,
            double temperature) {
    }

    /**
     * 对话中的一条消息。
     */
    private record ChatMessage(
            String role,
            String content) {
    }

    /**
     * 百炼返回的主要响应结构。
     */
    private record ChatCompletionResponse(
            List<ChatChoice> choices) {
    }

    /**
     * 百炼返回的一个候选答案。
     */
    private record ChatChoice(
            ChatMessage message) {
    }
}