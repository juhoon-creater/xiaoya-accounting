package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 分页查询存钱记录的查询参数。
 */
@Data
public class SavingsRecordPageQueryRequest {

    /** 当前页码，从 1 开始。 */
    @Min(value = 1, message = "页码必须大于或等于 1")
    private Integer page = 1;

    /** 每页数量默认 20，最大 100。 */
    @Min(value = 1, message = "每页条数必须大于或等于 1")
    @Max(value = 100, message = "每页条数不能大于 100")
    private Integer pageSize = 20;
}