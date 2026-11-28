package com.xiaoya.ai.service;

import com.xiaoya.ai.dto.BillDraftResponse;
import com.xiaoya.ai.dto.TextBillDraftRequest;

import java.time.LocalDate;

/**
 * AI 账单草稿业务接口。
 */
public interface BillDraftService {

    /**
     * 根据自然语言描述生成文字账单草稿。
     *
     * 该方法只返回草稿，不写入账单数据库。
     *
     * @param userId 当前登录用户 ID
     * @param request 用户文字和日期基准
     * @return 经过后端校验的账单草稿
     */
    BillDraftResponse generateTextDraft(
            Long userId,
            TextBillDraftRequest request
    );
    /**
     * 根据上传的语音生成账单草稿。
     *
     * @param userId 当前登录用户 ID
     * @param audioData 音频二进制内容
     * @param fileName 原始文件名
     * @param contentType 文件媒体类型
     * @param referenceDate 相对日期的解析基准
     * @return 经过后端校验的语音账单草稿
     */
    BillDraftResponse generateVoiceDraft(
            Long userId,
            byte[] audioData,
            String fileName,
            String contentType,
            LocalDate referenceDate
    );
    /**
     * 根据小票图片生成账单草稿。
     *
     * 该方法只返回草稿，不创建正式账单。
     *
     * @param userId 当前登录用户ID
     * @param imageData 小票图片二进制内容
     * @param fileName 原始文件名
     * @param contentType 图片媒体类型
     * @param defaultMood 用户预选的消费心情
     * @return 经过后端校验的小票账单草稿
     */
    BillDraftResponse generateReceiptDraft(
            Long userId,
            byte[] imageData,
            String fileName,
            String contentType,
            String defaultMood
    );
}