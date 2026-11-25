package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页查询存钱目标接口返回的分页数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SavingsGoalPageResponse {

    /** 符合筛选条件的目标总数。 */
    private Long total;

    /** 当前页码，从 1 开始。 */
    private Integer page;

    /** 当前设置的每页数量。 */
    private Integer pageSize;

    /** 当前页的存钱目标列表。 */
    private List<SavingsGoalResponse> rows;
}