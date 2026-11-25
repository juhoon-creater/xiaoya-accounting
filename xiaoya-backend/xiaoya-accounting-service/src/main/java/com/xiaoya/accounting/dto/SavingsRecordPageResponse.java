package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页查询存钱记录接口返回的分页数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsRecordPageResponse {

    /** 当前目标下的存钱记录总数。 */
    private Long total;

    /** 当前页码。 */
    private Integer page;

    /** 每页数量。 */
    private Integer pageSize;

    /** 当前页的存钱记录列表。 */
    private List<SavingsRecordResponse> rows;
}