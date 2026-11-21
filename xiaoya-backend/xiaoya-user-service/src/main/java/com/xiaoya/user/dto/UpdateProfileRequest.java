package com.xiaoya.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProfileRequest {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 30, message = "昵称长度不能超过30个字符")
    private String nickname;

    @Size(max = 500, message = "头像地址长度不能超过500个字符")
    @Pattern(
            regexp = "^/uploads/avatars/\\d+/[A-Za-z0-9._-]+$",
            message = "头像地址格式不正确"
    )
    private String avatarUrl;
}