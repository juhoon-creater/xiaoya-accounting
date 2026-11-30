package com.xiaoya.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * AI聊天消息分页查询参数。
 */
@Data
public class ChatMessagePageQueryRequest {

    /** 当前页码，默认第一页。 */
    @Min(value = 1, message = "页码必须大于或等于1")
    private Integer page = 1;

    /** 每页消息数量，默认20条，最多100条。 */
    @Min(value = 1, message = "每页条数必须大于或等于1")
    @Max(value = 100, message = "每页条数不能超过100")
    private Integer pageSize = 20;
}