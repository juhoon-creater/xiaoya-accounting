package com.xiaoya.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 查询当前用户接口的响应数据，不包含密码信息。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUserResponse {

    /** 当前用户 ID。 */
    private Long id;

    /** 当前用户名。 */
    private String username;
    /** 用户昵称。 */
    private String nickname;

    /** 头像地址。 */
    private String avatarUrl;

    /** 最近修改密码时间。 */
    private LocalDateTime passwordUpdatedAt;
    /** 用户注册时间。 */
    private LocalDateTime createdAt;
    /** 资料最近更新时间。 */
    private LocalDateTime updatedAt;
}