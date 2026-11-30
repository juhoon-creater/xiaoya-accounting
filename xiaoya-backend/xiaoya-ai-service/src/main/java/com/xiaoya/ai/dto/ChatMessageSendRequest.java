package com.xiaoya.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 向AI财务助手发送消息的请求。
 */
@Data
public class ChatMessageSendRequest {

    /**
     * 本轮请求唯一标识。
     *
     * 用户重复提交相同requestId时，
     * 后端返回第一次生成的消息，不重复调用模型。
     */
    @NotBlank(message = "requestId不能为空")
    @Pattern(
            regexp = "^[0-9a-fA-F]{8}-"
                    + "[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{4}-"
                    + "[0-9a-fA-F]{12}$",
            message = "requestId必须是标准UUID"
    )
    private String requestId;

    /**
     * 用户本次发送的问题。
     */
    @NotBlank(message = "消息内容不能为空")
    @Size(
            max = 2000,
            message = "消息内容不能超过2000个字符"
    )
    private String content;

    /**
     * 需要分析的月份。
     *
     * 不填写时默认使用服务器当前月份。
     */
    @Pattern(
            regexp = "^\\d{4}-(0[1-9]|1[0-2])$",
            message = "month格式必须为YYYY-MM"
    )
    private String month;

    /**
     * 需要分析的存钱目标。
     */
    @Positive(message = "savingsGoalId必须大于0")
    private Long savingsGoalId;

    /**
     * 清理requestId首尾空格。
     */
    public void setRequestId(String requestId) {
        this.requestId = requestId == null
                ? null
                : requestId.trim();
    }

    /**
     * 清理消息首尾空格。
     */
    public void setContent(String content) {
        this.content = content == null
                ? null
                : content.trim();
    }

    /**
     * 清理月份首尾空格。
     */
    public void setMonth(String month) {
        this.month = month == null
                || month.isBlank()
                ? null
                : month.trim();
    }
}