package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.common.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class RustFsDevImageService {

    private static final Set<String> ALLOWED_TYPES = Set.of("avatar", "dish", "review", "post", "merchant-logo", "test");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    private final RustFsDevProperties properties;
    private final RustFsDevStorageClient storageClient;

    public RustFsDevImageService(RustFsDevProperties properties, RustFsDevStorageClient storageClient) {
        this.properties = properties;
        this.storageClient = storageClient;
        validateProperties(properties);
    }

    public RustFsDevUploadImageVo uploadImage(MultipartFile file, String type) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "file must not be empty");
        }
        validateImageContentType(file.getContentType());

        String normalizedType = normalizeType(type);
        String extension = extractExtension(file.getOriginalFilename());
        String objectKey = normalizedType + "/"
                + LocalDate.now().format(DATE_FORMATTER)
                + "/" + UUID.randomUUID() + "." + extension;

        try (InputStream inputStream = file.getInputStream()) {
            storageClient.putObject(properties.getBucket(), objectKey, inputStream, file.getSize(), file.getContentType());
        } catch (Exception exception) {
            if (exception instanceof BusinessException businessException) {
                throw businessException;
            }
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload image to RustFS", exception);
        }

        return new RustFsDevUploadImageVo(
                properties.getBucket(),
                objectKey,
                previewUrl(objectKey),
                file.getContentType(),
                file.getSize()
        );
    }

    public RustFsDevImageObject preview(String objectKey) {
        String safeObjectKey = normalizeObjectKey(objectKey);
        return storageClient.getObject(properties.getBucket(), safeObjectKey);
    }

    private String previewUrl(String objectKey) {
        return joinUrl(properties.getPreviewBasePath(), objectKey);
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            return "test";
        }
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(normalized)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "type is invalid");
        }
        return normalized;
    }

    private String normalizeObjectKey(String objectKey) {
        if (!StringUtils.hasText(objectKey)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "object key is invalid");
        }
        String normalized = objectKey.trim().replace('\\', '/');
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        if (!StringUtils.hasText(normalized)
                || normalized.contains("..")
                || normalized.startsWith("/")
                || normalized.endsWith("/")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "object key is invalid");
        }
        return normalized;
    }

    private void validateImageContentType(String contentType) {
        if (!StringUtils.hasText(contentType) || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "file must be an image");
        }
    }

    private String extractExtension(String filename) {
        if (!StringUtils.hasText(filename)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "image filename is invalid");
        }
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "image filename is invalid");
        }
        String extension = filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "image type is invalid");
        }
        return extension;
    }

    private void validateProperties(RustFsDevProperties properties) {
        if (!StringUtils.hasText(properties.getEndpoint())) {
            throw new IllegalStateException("RustFS endpoint must be configured");
        }
        if (!StringUtils.hasText(properties.getAccessKey())) {
            throw new IllegalStateException("RustFS access key must be configured");
        }
        if (!StringUtils.hasText(properties.getSecretKey())) {
            throw new IllegalStateException("RustFS secret key must be configured");
        }
        if (!StringUtils.hasText(properties.getBucket())) {
            throw new IllegalStateException("RustFS bucket must be configured");
        }
        if (!StringUtils.hasText(properties.getPreviewBasePath())) {
            throw new IllegalStateException("RustFS preview base path must be configured");
        }
    }

    private String joinUrl(String baseUrl, String path) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
        return normalizedBaseUrl + "/" + normalizedPath;
    }
}
