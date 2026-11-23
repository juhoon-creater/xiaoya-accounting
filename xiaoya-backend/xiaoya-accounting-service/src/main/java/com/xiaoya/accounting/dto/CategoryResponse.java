package com.xiaoya.accounting.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分类接口的响应数据，只包含接口文档规定的字段。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryResponse {
    /** 分类 ID。 */
    private Long id;

    /** 分类名称。 */
    private String name;

    /** 收支类型：EXPENSE 或 INCOME。 */
    private String type;

    /** true 表示系统分类，false 表示用户自定义分类。 */
    private Boolean system;

    /** 分类是否启用。 */
    private Boolean active;

    /** 分类显示顺序。 */
    private Integer sortOrder;
}