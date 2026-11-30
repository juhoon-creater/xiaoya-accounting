package com.xiaoya.ai.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建AI聊天会话请求。
 */
@Data
public class ChatSessionCreateRequest {

    /**
     * 会话标题。
     *
     * 不填写或只填写空格时，后端使用“新对话”。
     */
    @Size(
            min = 1,
            max = 100,
            message = "会话标题长度必须为1到100个字符"
    )
    private String title;

    /**
     * 接收标题时先去除首尾空格。
     *
     * 纯空格会转换成null，后续由Service使用默认标题。
     */
    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            this.title = null;
            return;
        }

        this.title = title.trim();
    }
}