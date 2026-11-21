package com.xiaoya.user.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 头像文件存储配置，从 Apollo 中读取。
 */
@Data
@Component
@ConfigurationProperties(prefix = "xiaoya.avatar")
public class AvatarProperties {

    /** 头像文件在服务器磁盘中的保存目录。 */
    private String uploadDir;

    /** 返回给前端的头像访问地址前缀。 */
    private String publicPrefix;
}