package com.xiaoya.ai.client.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.xiaoya.ai.client.LargeLanguageModelClient;
import com.xiaoya.ai.config.AiModelProperties;
import com.xiaoya.ai.dto.ModelChatMessage;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 通过百炼OpenAI兼容接口调用通义千问。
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

    /** 大模型允许的聊天消息角色。 */
    private static final Set<String> ALLOWED_ROLES =
            Set.of("user", "assistant");

    /** 用于发送HTTPS请求的Spring客户端。 */
    private final RestClient restClient;

    /** 百炼聊天接口的完整地址。 */
    private final String chatCompletionsUrl;

    /** 当前使用的模型名称。 */
    private final String modelName;

    /**
     * 根据Apollo配置和环境变量创建真实模型客户端。
     */
    public DashScopeLargeLanguageModelClient(
            AiModelProperties properties) {

        validateProperties(properties);

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(
                        properties.getConnectTimeout()
                )
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(
                properties.getReadTimeout()
        );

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
                removeTrailingSlash(
                        properties.getBaseUrl()
                ) + "/chat/completions";

        this.modelName = properties.getModelName();
    }

    /**
     * 单次生成。
     *
     * 智能记账和AI分析报告继续调用该方法。
     */
    @Override
    public String generate(
            String systemPrompt,
            String userPrompt) {

        return requestCompletion(
                systemPrompt,
                List.of(
                        new ModelChatMessage(
                                "user",
                                userPrompt
                        )
                ),
                0.1,
                2000
        );
    }

    /**
     * 多轮聊天。
     *
     * messages中包含以前的用户消息、AI回复
     * 以及本次用户问题。
     */
    @Override
    public String chat(
            String systemPrompt,
            List<ModelChatMessage> messages) {

        return requestCompletion(
                systemPrompt,
                messages,
                0.3,
                300
        );
    }

    /**
     * 构造百炼请求并取得模型返回内容。
     *
     * @param systemPrompt 系统规则
     * @param messages 对话消息
     * @param temperature 回答随机程度
     * @param maxTokens 模型最多生成的Token数量
     * @return 模型生成的文本
     */
    private String requestCompletion(
            String systemPrompt,
            List<ModelChatMessage> messages,
            double temperature,
            int maxTokens) {

        if (!StringUtils.hasText(systemPrompt)) {
            throw new IllegalArgumentException(
                    "systemPrompt不能为空"
            );
        }

        if (messages == null || messages.isEmpty()) {
            throw new IllegalArgumentException(
                    "模型消息列表不能为空"
            );
        }

        if (maxTokens <= 0) {
            throw new IllegalArgumentException(
                    "maxTokens必须大于0"
            );
        }

        List<ChatMessage> requestMessages =
                new ArrayList<>();

        /*
         * system消息放在第一条，
         * 它的优先级高于普通用户消息。
         */
        requestMessages.add(
                new ChatMessage(
                        "system",
                        systemPrompt
                )
        );

        for (ModelChatMessage message : messages) {
            requestMessages.add(
                    toApiMessage(message)
            );
        }

        ChatCompletionRequest request =
                new ChatCompletionRequest(
                        modelName,
                        requestMessages,
                        temperature,
                        maxTokens
                );

        try {
            ChatCompletionResponse response =
                    restClient.post()
                            .uri(chatCompletionsUrl)
                            .body(request)
                            .retrieve()
                            .body(
                                    ChatCompletionResponse.class
                            );

            return extractContent(response);
        } catch (RestClientResponseException exception) {
            int statusCode =
                    exception.getStatusCode().value();

            log.warn(
                    "模型平台返回错误状态，status={}",
                    statusCode
            );

            if (statusCode
                    == HttpStatus.TOO_MANY_REQUESTS
                    .value()) {

                throw AiModelException.requestLimited();
            }

            throw AiModelException
                    .serviceUnavailable(exception);
        } catch (RestClientException exception) {
            log.error(
                    "连接模型平台失败，exceptionType={}",
                    exception.getClass().getSimpleName()
            );

            throw AiModelException
                    .serviceUnavailable(exception);
        }
    }

    /**
     * 将内部聊天消息转换为百炼消息格式。
     */
    private ChatMessage toApiMessage(
            ModelChatMessage message) {

        if (message == null
                || !StringUtils.hasText(message.role())
                || !StringUtils.hasText(message.content())) {

            throw new IllegalArgumentException(
                    "模型消息内容不完整"
            );
        }

        String normalizedRole =
                message.role()
                        .trim()
                        .toLowerCase(Locale.ROOT);

        if (!ALLOWED_ROLES.contains(normalizedRole)) {
            throw new IllegalArgumentException(
                    "模型消息角色不合法"
            );
        }

        return new ChatMessage(
                normalizedRole,
                message.content()
        );
    }

    /**
     * 从百炼响应中取得模型生成的文字。
     */
    private String extractContent(
            ChatCompletionResponse response) {

        if (response == null
                || response.choices() == null
                || response.choices().isEmpty()
                || response.choices()
                .getFirst()
                .message() == null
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
                .content()
                .trim();
    }

    /**
     * 服务启动时检查真实模型必需配置。
     */
    private void validateProperties(
            AiModelProperties properties) {

        if (!StringUtils.hasText(
                properties.getBaseUrl())) {

            throw new IllegalStateException(
                    "AI模型 base-url 未配置"
            );
        }

        if (!StringUtils.hasText(
                properties.getModelName())) {

            throw new IllegalStateException(
                    "AI模型 model-name 未配置"
            );
        }

        if (!StringUtils.hasText(
                properties.getApiKey())) {

            throw new IllegalStateException(
                    "环境变量 XIAOYA_AI_API_KEY 未配置"
            );
        }
    }

    /**
     * 删除地址末尾斜杠，避免拼接成双斜杠。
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
     *
     * maxTokens会转换成百炼接口要求的max_tokens。
     */
    private record ChatCompletionRequest(
            String model,
            List<ChatMessage> messages,
            double temperature,
            @JsonProperty("max_tokens")
            int maxTokens
    ) {
    }

    /**
     * 百炼接口中的一条消息。
     */
    private record ChatMessage(
            String role,
            String content
    ) {
    }

    /**
     * 百炼返回的响应结构。
     */
    private record ChatCompletionResponse(
            List<ChatChoice> choices
    ) {
    }

    /**
     * 百炼返回的一个候选答案。
     */
    private record ChatChoice(
            ChatMessage message
    ) {
    }
}