package com.xiaoya.user.config;

import com.xiaoya.user.config.AvatarProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

/**
 * 将磁盘中的头像文件映射成浏览器可访问的地址。
 */
@Configuration
@RequiredArgsConstructor
public class AvatarWebConfig implements WebMvcConfigurer {

    private final AvatarProperties avatarProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String prefix = avatarProperties.getPublicPrefix()
                .replaceAll("/+$", "");

        String location = Path.of(avatarProperties.getUploadDir())
                .toAbsolutePath()
                .normalize()
                .toUri()
                .toString();

        if (!location.endsWith("/")) {
            location += "/";
        }

        registry.addResourceHandler(prefix + "/**")
                .addResourceLocations(location);
    }
}