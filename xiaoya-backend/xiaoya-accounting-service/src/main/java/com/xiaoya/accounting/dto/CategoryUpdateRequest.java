package com.xiaoya.accounting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改用户自定义分类的请求参数。
 */
@Data
public class CategoryUpdateRequest {

    /** 修改后的分类名称。 */
    @NotBlank(message = "分类名称不能为空")
    @Size(max = 40, message = "分类名称不能超过40个字符")
    private String name;

    /** 修改后的收支类型。 */
    @NotBlank(message = "分类类型不能为空")
    @Pattern(
            regexp = "^(EXPENSE|INCOME)$",
            message = "分类类型只能是EXPENSE或INCOME"
    )
    private String type;

    /** 分类显示顺序。 */
    @NotNull(message = "排序值不能为空")
    @Min(value = 0, message = "排序值不能小于0")
    @Max(value = 9999, message = "排序值不能超过9999")
    private Integer sortOrder;

    /** 分类是否启用。 */
    @NotNull(message = "启用状态不能为空")
    private Boolean active;
}