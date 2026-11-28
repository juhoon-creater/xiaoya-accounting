package com.xiaoya.ai.client.impl;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.xiaoya.ai.client.SpeechRecognitionClient;
import com.xiaoya.ai.config.SpeechRecognitionProperties;
import com.xiaoya.ai.exception.AiModelException;
import com.xiaoya.ai.exception.AiRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.*;

import java.net.http.HttpClient;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * 使用百炼Qwen-Audio模型将音频识别为文字。
 */
@Slf4j
@Service
@ConditionalOnProperty(
        prefix = "xiaoya.ai.speech",
        name = "mock-enabled",
        havingValue = "false"
)
public class DashScopeSpeechRecognitionClient
        implements SpeechRecognitionClient {

    private final RestClient restClient;
    private final String recognitionUrl;
    private final String modelName;

    public DashScopeSpeechRecognitionClient(
            SpeechRecognitionProperties properties) {

        validateProperties(properties);

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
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
                .defaultHeader(
                        "X-DashScope-SSE",
                        "disable"
                )
                .build();

        this.recognitionUrl =
                removeTrailingSlash(properties.getBaseUrl())
                        + "/services/aigc/"
                        + "multimodal-generation/generation";

        this.modelName = properties.getModelName();
    }

    @Override
    public String transcribe(
            byte[] audioData,
            String fileName,
            String contentType) {

        String format = getFormat(fileName);
        String dataUri = buildDataUri(
                audioData,
                format
        );

        SpeechRequest request = new SpeechRequest(
                modelName,
                new SpeechInput(List.of(
                        new SpeechMessage(
                                "user",
                                List.of(new SpeechContent(
                                        "input_audio",
                                        new InputAudio(dataUri)
                                ))
                        )
                )),
                new SpeechParameters(format)
        );

        try {
            SpeechResponse response = restClient
                    .post()
                    .uri(recognitionUrl)
                    .body(request)
                    .retrieve()
                    .body(SpeechResponse.class);

            if (response == null
                    || response.output() == null
                    || !StringUtils.hasText(
                    response.output().text())) {
                throw AiRequestException
                        .speechNotRecognized();
            }

            log.info(
                    "语音识别完成，audioSize={}, textLength={}",
                    audioData.length,
                    response.output().text().length()
            );

            return response.output().text().trim();
        } catch (RestClientResponseException exception) {
            int status = exception
                    .getStatusCode()
                    .value();

            log.warn(
                    "语音平台返回错误状态，status={}",
                    status
            );

            if (status == 429) {
                throw AiModelException.requestLimited();
            }

            if (status == 400 || status == 422) {
                throw AiRequestException
                        .speechNotRecognized();
            }

            throw AiModelException
                    .serviceUnavailable(exception);
        } catch (RestClientException exception) {
            log.error(
                    "连接语音平台失败，exceptionType={}",
                    exception.getClass().getSimpleName()
            );

            throw AiModelException
                    .serviceUnavailable(exception);
        }
    }

    /**
     * 把音频二进制转换为百炼支持的Base64 Data URI。
     */
    private String buildDataUri(
            byte[] audioData,
            String format) {

        String mediaType = switch (format) {
            case "mp3" -> "audio/mpeg";
            case "m4a" -> "audio/mp4";
            case "wav" -> "audio/wav";
            case "aac" -> "audio/aac";
            default -> throw AiRequestException
                    .fileTypeNotSupported();
        };

        return "data:" + mediaType
                + ";base64,"
                + Base64.getEncoder()
                .encodeToString(audioData);
    }

    /**
     * 从文件名取得百炼所需的音频格式。
     */
    private String getFormat(String fileName) {
        String extension =
                StringUtils.getFilenameExtension(fileName);

        if (!StringUtils.hasText(extension)) {
            throw AiRequestException
                    .fileTypeNotSupported();
        }

        return extension.toLowerCase(Locale.ROOT);
    }

    /**
     * 启动时检查真实语音识别所需配置。
     */
    private void validateProperties(
            SpeechRecognitionProperties properties) {

        if (!StringUtils.hasText(properties.getBaseUrl())) {
            throw new IllegalStateException(
                    "语音识别base-url未配置"
            );
        }

        if (!StringUtils.hasText(properties.getModelName())) {
            throw new IllegalStateException(
                    "语音识别model-name未配置"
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

    /** 百炼语音请求。 */
    private record SpeechRequest(
            String model,
            SpeechInput input,
            SpeechParameters parameters) {
    }

    /** 请求中的消息集合。 */
    private record SpeechInput(
            List<SpeechMessage> messages) {
    }

    /** 一条用户消息。 */
    private record SpeechMessage(
            String role,
            List<SpeechContent> content) {
    }

    /** 消息中的音频内容。 */
    private record SpeechContent(
            String type,
            @JsonProperty("input_audio")
            InputAudio inputAudio) {
    }

    /** Base64编码后的音频。 */
    private record InputAudio(String data) {
    }

    /** 音频格式参数。 */
    private record SpeechParameters(String format) {
    }

    /** 百炼语音响应。 */
    private record SpeechResponse(SpeechOutput output) {
    }

    /** 响应中的识别文字。 */
    private record SpeechOutput(String text) {
    }
}