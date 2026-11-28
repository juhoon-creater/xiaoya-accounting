package com.xiaoya.ai.client.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.xiaoya.ai.client.ReceiptOcrClient;
import com.xiaoya.ai.config.ReceiptOcrProperties;
import com.xiaoya.ai.exception.AiModelException;
import com.xiaoya.ai.exception.AiRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition
        .ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * 使用百炼视觉模型识别小票图片。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.receipt",
        name = "mock-enabled",
        havingValue = "false"
)
public class DashScopeReceiptOcrClient
        implements ReceiptOcrClient {

    /** 发送百炼请求的HTTP客户端。 */
    private final RestClient restClient;

    /** OpenAI兼容模式的聊天接口地址。 */
    private final String chatCompletionsUrl;

    /** 当前使用的视觉模型名称。 */
    private final String modelName;

    public DashScopeReceiptOcrClient(
            ReceiptOcrProperties properties) {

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
                removeTrailingSlash(properties.getBaseUrl())
                        + "/chat/completions";

        this.modelName = properties.getModelName();
    }

    /**
     * 将小票图片交给视觉模型并返回识别文字。
     */
    @Override
    public String recognize(
            byte[] imageData,
            String fileName,
            String contentType) {

        String dataUri = buildDataUri(
                imageData,
                fileName
        );

        ReceiptRequest request = new ReceiptRequest(
                modelName,
                List.of(new ReceiptMessage(
                        "user",
                        List.of(
                                ReceiptContent.image(dataUri),
                                ReceiptContent.text("""
                                        请识别这张消费小票。
                                        提取商家名称、总金额、消费日期时间和商品信息。
                                        只输出图片中真实存在的信息，无法确定的字段写“未识别”。
                                        不要推测，不要输出Markdown。
                                        """)
                        )
                )),
                0
        );

        try {
            ReceiptResponse response = restClient
                    .post()
                    .uri(chatCompletionsUrl)
                    .body(request)
                    .retrieve()
                    .body(ReceiptResponse.class);

            String recognizedText =
                    extractRecognizedText(response);

            log.info(
                    "小票OCR完成，imageSize={}, textLength={}",
                    imageData.length,
                    recognizedText.length()
            );

            return recognizedText;
        } catch (RestClientResponseException exception) {
            int status = exception
                    .getStatusCode()
                    .value();

            log.warn(
                    "小票OCR平台返回错误状态，status={}",
                    status
            );

            if (status == 429) {
                throw AiModelException.requestLimited();
            }

            throw AiModelException
                    .serviceUnavailable(exception);
        } catch (RestClientException exception) {
            log.error(
                    "连接小票OCR平台失败，exceptionType={}",
                    exception.getClass().getSimpleName()
            );

            throw AiModelException
                    .serviceUnavailable(exception);
        }
    }

    /**
     * 从百炼响应中取得识别文字。
     */
    private String extractRecognizedText(
            ReceiptResponse response) {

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
                    "无法识别小票内容"
            );
        }

        return response.choices()
                .getFirst()
                .message()
                .content()
                .trim();
    }

    /**
     * 将图片转换为百炼支持的Base64 Data URI。
     */
    private String buildDataUri(
            byte[] imageData,
            String fileName) {

        String extension =
                StringUtils.getFilenameExtension(fileName);

        if (!StringUtils.hasText(extension)) {
            throw AiRequestException
                    .imageTypeNotSupported();
        }

        String mediaType = switch (
                extension.toLowerCase(Locale.ROOT)) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> throw AiRequestException
                    .imageTypeNotSupported();
        };

        return "data:" + mediaType
                + ";base64,"
                + Base64.getEncoder()
                .encodeToString(imageData);
    }

    /**
     * 服务启动时检查真实OCR所需配置。
     */
    private void validateProperties(
            ReceiptOcrProperties properties) {

        if (!StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException(
                    "小票OCR base-url未配置"
            );
        }

        if (!StringUtils.hasText(properties.getModelName())) {
            throw new IllegalStateException(
                    "小票OCR model-name未配置"
            );
        }

        if (!StringUtils.hasText(properties.getApiKey())) {
            throw new IllegalStateException(
                    "环境变量XIAOYA_AI_API_KEY未配置"
            );
        }
    }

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

    /** 百炼小票OCR请求。 */
    private record ReceiptRequest(
            String model,
            List<ReceiptMessage> messages,
            double temperature) {
    }

    /** 一条视觉模型消息。 */
    private record ReceiptMessage(
            String role,
            List<ReceiptContent> content) {
    }

    /** 图片或文字形式的消息内容。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record ReceiptContent(
            String type,
            @JsonProperty("image_url")
            ImageUrl imageUrl,
            String text) {

        private static ReceiptContent image(String dataUri) {
            return new ReceiptContent(
                    "image_url",
                    new ImageUrl(dataUri),
                    null
            );
        }

        private static ReceiptContent text(String text) {
            return new ReceiptContent(
                    "text",
                    null,
                    text
            );
        }
    }

    /** Base64图片地址。 */
    private record ImageUrl(String url) {
    }

    /** 百炼视觉模型响应。 */
    private record ReceiptResponse(
            List<ReceiptChoice> choices) {
    }

    /** 一条候选响应。 */
    private record ReceiptChoice(
            ReceiptResponseMessage message) {
    }

    /** 模型返回的识别文字。 */
    private record ReceiptResponseMessage(
            String content) {
    }
}