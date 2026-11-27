package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页查询通知接口返回的数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPageResponse {

    private Long total;
    private Integer page;
    private Integer pageSize;
    private List<NotificationResponse> rows;
}