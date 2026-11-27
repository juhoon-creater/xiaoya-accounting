package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页查询提醒接口返回的分页数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReminderPageResponse {

    /** 符合筛选条件的提醒总数。 */
    private Long total;

    /** 当前页码，从 1 开始。 */
    private Integer page;

    /** 每页返回的提醒数量。 */
    private Integer pageSize;

    /** 当前页的提醒列表。 */
    private List<ReminderResponse> rows;
}