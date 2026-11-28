package com.xiaoya.ai.validation;

import com.xiaoya.ai.exception.AiRequestException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

/**
 * 校验小票图片的大小、扩展名和真实文件头。
 */
@Component
public class ReceiptImageValidator {

    /** 小票图片最大为10MB。 */
    private static final long MAX_FILE_SIZE =
            10L * 1024L * 1024L;

    /** 接口文档允许的图片扩展名。 */
    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of("jpg", "jpeg", "png", "webp");

    /**
     * 校验上传的小票图片。
     */
    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw AiRequestException.invalidParameter(
                    "小票图片不能为空"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw AiRequestException.fileTooLarge();
        }

        String extension = StringUtils.getFilenameExtension(
                file.getOriginalFilename()
        );

        if (!StringUtils.hasText(extension)) {
            throw AiRequestException.imageTypeNotSupported();
        }

        extension = extension.toLowerCase(Locale.ROOT);

        if (!SUPPORTED_EXTENSIONS.contains(extension)
                || !hasValidSignature(file, extension)) {
            throw AiRequestException.imageTypeNotSupported();
        }
    }

    /**
     * 检查真实文件头，防止只修改扩展名伪装图片。
     */
    private boolean hasValidSignature(
            MultipartFile file,
            String extension) {

        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(12);

            return switch (extension) {
                case "jpg", "jpeg" -> isJpeg(header);
                case "png" -> isPng(header);
                case "webp" -> isWebp(header);
                default -> false;
            };
        } catch (IOException exception) {
            throw AiRequestException.invalidParameter(
                    "无法读取小票图片"
            );
        }
    }

    private boolean isJpeg(byte[] header) {
        return header.length >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] header) {
        return header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 'P'
                && header[2] == 'N'
                && header[3] == 'G';
    }

    private boolean isWebp(byte[] header) {
        return header.length >= 12
                && matches(header, 0, "RIFF")
                && matches(header, 8, "WEBP");
    }

    private boolean matches(
            byte[] source,
            int offset,
            String expected) {

        for (int index = 0;
             index < expected.length();
             index++) {
            if (source[offset + index]
                    != (byte) expected.charAt(index)) {
                return false;
            }
        }

        return true;
    }
}