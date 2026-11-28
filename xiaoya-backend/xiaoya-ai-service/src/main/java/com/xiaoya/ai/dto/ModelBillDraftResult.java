package com.xiaoya.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * 承接大模型返回的原始账单解析结果。
 *
 * 该对象中的数据不可信，必须经过业务层校验后，
 * 才能转换为对外返回的账单草稿。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ModelBillDraftResult(

        /** 模型推断的收支类型。 */
        String transactionType,

        /** 模型从可用分类中选择的分类 ID。 */
        Long categoryId,

        /** 模型选择的分类名称。 */
        String categoryName,

        /** 模型提取的金额。 */
        String amount,

        /** 模型解析出的 YYYY-MM-DD 日期。 */
        String transactionDate,

        /** 模型提取的账单备注。 */
        String remark,

        /** 模型识别的消费心情。 */
        String mood,

        /** 模型对本次解析结果的置信度。 */
        String confidence,

        /** 模型认为需要用户确认的问题。 */
        List<String> warnings) {
}