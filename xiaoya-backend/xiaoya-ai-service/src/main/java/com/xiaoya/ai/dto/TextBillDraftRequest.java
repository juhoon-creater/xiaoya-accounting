package com.xiaoya.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 文字生成账单草稿的请求参数。
 */
@Data
public class TextBillDraftRequest {

    /**
     * 用户输入的自然语言记账描述。
     */
    @NotBlank(message = "记账描述不能为空")
    @Size(
            max = 1000,
            message = "记账描述不能超过1000个字符"
    )
    private String text;

    /**
     * 解析“今天”“昨天”等相对日期时使用的基准日期。
     * 不传时使用服务器当前日期。
     */
    private LocalDate referenceDate;
}