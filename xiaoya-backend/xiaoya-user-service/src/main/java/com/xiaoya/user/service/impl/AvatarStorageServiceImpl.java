package com.xiaoya.user.service.impl;

import com.xiaoya.user.config.AvatarProperties;
import com.xiaoya.user.exception.AvatarUploadException;
import com.xiaoya.user.service.AvatarStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/**
 * 将头像保存到当前服务器磁盘。
 * 部署后可替换为 ECS 磁盘或 OSS 存储实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AvatarStorageServiceImpl implements AvatarStorageService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final AvatarProperties avatarProperties;

    /**
     * 校验并保存头像，文件名由服务端生成，不使用用户提供的原始文件名。
     */
    @Override
    public String storeAvatar(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            log.warn("头像上传被拒绝：文件为空，userId={}", userId);
            throw new AvatarUploadException(
                    AvatarUploadException.Reason.EMPTY_FILE,
                    "头像文件不能为空"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            log.warn("头像上传被拒绝：文件超过5MB，userId={}", userId);
            throw new AvatarUploadException(
                    AvatarUploadException.Reason.FILE_TOO_LARGE,
                    "头像文件不能超过5MB"
            );
        }

        String extension = EXTENSIONS.get(file.getContentType());
        if (extension == null) {
            log.warn("头像上传被拒绝：文件类型不支持，userId={}", userId);
            throw new AvatarUploadException(
                    AvatarUploadException.Reason.UNSUPPORTED_TYPE,
                    "头像只支持JPG、PNG或WebP格式"
            );
        }

        Path root = Path.of(avatarProperties.getUploadDir())
                .toAbsolutePath()
                .normalize();
        Path userDirectory = root.resolve(userId.toString()).normalize();

        try {
            Files.createDirectories(userDirectory);

            String fileName = UUID.randomUUID() + extension;
            Path target = userDirectory.resolve(fileName).normalize();

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(
                        inputStream,
                        target,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

            log.info("头像文件保存成功，userId={}, fileSize={}",
                    userId, file.getSize());

            String prefix = avatarProperties.getPublicPrefix()
                    .replaceAll("/+$", "");

            return prefix + "/" + userId + "/" + fileName;
        } catch (IOException exception) {
            log.error("头像文件保存失败，userId={}", userId, exception);
            throw new AvatarUploadException(
                    AvatarUploadException.Reason.STORAGE_FAILURE,
                    "头像保存失败",
                    exception
            );
        }
    }
}
