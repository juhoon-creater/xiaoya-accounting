package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新增用户自定义分类的请求参数。
 */
@Data
public class CategoryCreateRequest {

    /** 分类名称，同一用户的同类型分类不能重复。 */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 40, message = "分类名称不能超过40个字符")
    private String name;

    /** 收支类型，只允许 EXPENSE 或 INCOME。 */
    @NotBlank(message = "分类类型不能为空")
    @Pattern(
            regexp = "^(EXPENSE|INCOME)$",
            message = "分类类型只能是EXPENSE或INCOME"
    )
    private String type;

    /** 显示顺序，数值越小越靠前。 */
    @Min(value = 0, message = "排序值不能小于0")
    @Max(value = 9999, message = "排序值不能超过9999")
    private Integer sortOrder = 0;
}