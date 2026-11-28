package com.xiaoya.ai.validation;

import com.xiaoya.ai.exception.AiRequestException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;

import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;

/**
 * 校验语音记账上传的音频文件。
 */
@Component
public class AudioUploadValidator {

    /** 音频文件最大为10MB。 */
    private static final long MAX_FILE_SIZE =
            10L * 1024L * 1024L;

    /** 接口文档允许的音频扩展名。 */
    private static final Set<String> SUPPORTED_EXTENSIONS =
            Set.of("mp3", "m4a", "wav", "aac");
    /** 接口文档规定的最大音频时长。 */
    private static final double MAX_DURATION_SECONDS = 60.0;

    /** Tika解析出的音频时长字段。 */
    private static final String DURATION_METADATA =
            "xmpDM:duration";

    /**
     * 校验音频是否满足上传要求。
     *
     * @param file 用户上传的音频
     */
    public void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw AiRequestException.invalidParameter(
                    "音频文件不能为空"
            );
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw AiRequestException.fileTooLarge();
        }

        String extension = getExtension(
                file.getOriginalFilename()
        );

        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw AiRequestException.fileTypeNotSupported();
        }

        if (!hasExpectedSignature(file, extension)) {
            throw AiRequestException.fileTypeNotSupported();
        }
        validateDuration(file);
    }

    /**
     * 取得小写文件扩展名。
     */
    private String getExtension(String fileName) {
        String extension =
                StringUtils.getFilenameExtension(fileName);

        if (!StringUtils.hasText(extension)) {
            throw AiRequestException.fileTypeNotSupported();
        }

        return extension.toLowerCase(Locale.ROOT);
    }

    /**
     * 检查文件头特征，不能只相信用户提供的扩展名。
     */
    private boolean hasExpectedSignature(
            MultipartFile file,
            String extension) {

        byte[] header;

        try (InputStream inputStream =
                     file.getInputStream()) {
            header = inputStream.readNBytes(12);
        } catch (IOException exception) {
            throw AiRequestException.invalidParameter(
                    "无法读取音频文件"
            );
        }

        return switch (extension) {
            case "wav" -> isWav(header);
            case "m4a" -> isM4a(header);
            case "mp3" -> isMp3(header);
            case "aac" -> isAac(header);
            default -> false;
        };
    }

    /**
     * WAV 文件以 RIFF 开头，并在第9字节处包含 WAVE。
     */
    private boolean isWav(byte[] header) {
        return header.length >= 12
                && matches(header, 0, "RIFF")
                && matches(header, 8, "WAVE");
    }

    /**
     * M4A 属于 MP4 容器，第5至8字节通常为 ftyp。
     */
    private boolean isM4a(byte[] header) {
        return header.length >= 8
                && matches(header, 4, "ftyp");
    }

    /**
     * MP3 通常以 ID3 或 MPEG 帧同步标记开头。
     */
    private boolean isMp3(byte[] header) {
        return header.length >= 3
                && (matches(header, 0, "ID3")
                || hasFrameSync(header));
    }

    /**
     * AAC 通常以 ADIF 或 ADTS 帧同步标记开头。
     */
    private boolean isAac(byte[] header) {
        return header.length >= 4
                && (matches(header, 0, "ADIF")
                || hasFrameSync(header));
    }

    /**
     * 检查 MPEG/ADTS 的帧同步标记。
     */
    private boolean hasFrameSync(byte[] header) {
        return header.length >= 2
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xE0) == 0xE0;
    }

    /**
     * 比较文件头指定位置的 ASCII 字符。
     */
    private boolean matches(
            byte[] source,
            int offset,
            String expected) {

        if (source.length < offset + expected.length()) {
            return false;
        }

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
    /**
     * 读取音频元数据并校验实际时长。
     */
    private void validateDuration(MultipartFile file) {
        Metadata metadata = new Metadata();

        try (InputStream inputStream =
                     file.getInputStream()) {

            AutoDetectParser parser =
                    new AutoDetectParser();

            parser.parse(
                    inputStream,
                    new DefaultHandler(),
                    metadata,
                    new ParseContext()
            );

            String durationValue =
                    metadata.get(DURATION_METADATA);

            if (!StringUtils.hasText(durationValue)) {
                throw AiRequestException.invalidParameter(
                        "无法读取音频时长"
                );
            }

            double durationSeconds =
                    Double.parseDouble(durationValue);

            if (!Double.isFinite(durationSeconds)
                    || durationSeconds <= 0) {
                throw AiRequestException.invalidParameter(
                        "音频时长无效"
                );
            }

            if (durationSeconds > MAX_DURATION_SECONDS) {
                throw AiRequestException.invalidParameter(
                        "音频时长不能超过60秒"
                );
            }
        } catch (AiRequestException exception) {
            throw exception;
        } catch (IOException
                 | SAXException
                 | TikaException
                 | NumberFormatException exception) {

            throw AiRequestException.invalidParameter(
                    "无法读取音频时长"
            );
        }
    }
}