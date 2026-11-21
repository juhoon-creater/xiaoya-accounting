package com.xiaoya.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 头像上传成功后的响应数据。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AvatarUploadResponse {

    /** 前端能够访问并保存到个人资料中的头像地址。 */
    private String avatarUrl;
}