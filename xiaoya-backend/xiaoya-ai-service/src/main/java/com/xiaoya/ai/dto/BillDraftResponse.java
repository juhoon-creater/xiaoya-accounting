package com.xiaoya.ai.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * 返回给前端的统一账单草稿。
 *
 * @param transactionType 收支类型
 * @param categoryId 已验证的分类 ID
 * @param categoryName 已验证的分类名称
 * @param amount 已规范化的金额
 * @param transactionDate 已解析的账单日期
 * @param remark 账单备注
 * @param mood 消费心情
 * @param sourceType AI 输入来源
 * @param recognizedText 本次识别的原始文字
 * @param confidence 整体置信度
 * @param missingFields 缺失的必填字段
 * @param warnings 需要用户检查的问题
 */
public record BillDraftResponse(
        String transactionType,
        Long categoryId,
        String categoryName,
        String amount,
        LocalDate transactionDate,
        String remark,
        String mood,
        String sourceType,
        String recognizedText,
        String confidence,
        List<String> missingFields,
        List<String> warnings) {
}