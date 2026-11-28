package com.xiaoya.ai.client;

/**
 * 语音识别客户端统一接口。
 */
public interface SpeechRecognitionClient {

    /**
     * 将音频内容识别为文字。
     *
     * @param audioData 音频二进制内容
     * @param fileName 原始文件名
     * @param contentType 文件媒体类型
     * @return 识别出的文字
     */
    String transcribe(
            byte[] audioData,
            String fileName,
            String contentType
    );
}