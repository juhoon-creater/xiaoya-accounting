package com.xiaoya.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改密码接口的请求参数。
 */
@Data
public class ChangePasswordRequest {

    /** 当前密码，用于确认操作者身份。 */
    @NotBlank(message = "当前密码不能为空")
    private String currentPassword;

    /** 新密码，必须符合系统密码长度规则。 */
    @NotBlank(message = "新密码不能为空")
    @Size(min = 8, max = 72, message = "新密码长度必须是8到72个字符")
    private String newPassword;
}