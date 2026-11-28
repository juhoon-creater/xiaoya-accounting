package com.xiaoya.ai.client;

/**
 * 小票图片文字识别客户端。
 *
 * 负责把小票图片转换为结构化文字，
 * 不负责创建正式账单。
 */
public interface ReceiptOcrClient {

    /**
     * 识别小票图片中的商家、金额和消费时间。
     *
     * @param imageData 图片二进制内容
     * @param fileName 原始文件名
     * @param contentType 图片媒体类型
     * @return 从小票中识别出的文字
     */
    String recognize(
            byte[] imageData,
            String fileName,
            String contentType
    );
}