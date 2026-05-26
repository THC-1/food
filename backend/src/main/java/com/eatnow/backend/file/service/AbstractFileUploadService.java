package com.eatnow.backend.file.service;

import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.file.vo.UploadImageVo;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

abstract class AbstractFileUploadService implements FileUploadService {

    private static final Set<String> ALLOWED_TYPES = Set.of("avatar", "dish", "review", "post", "merchant-logo");
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;

    @Override
    public UploadImageVo uploadImage(MultipartFile file, String type) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "file must not be empty");
        }
        validateImageContentType(file.getContentType());

        String normalizedType = normalizeType(type);
        String extension = extractExtension(file.getOriginalFilename());
        String datePath = LocalDate.now().format(DATE_FORMATTER);
        String filename = UUID.randomUUID() + "." + extension;
        String objectKey = normalizedType + "/" + datePath + "/" + filename;

        store(file, objectKey);
        return new UploadImageVo(publicUrl(objectKey));
    }

    protected abstract void store(MultipartFile file, String objectKey);

    protected abstract String publicUrl(String objectKey);

    protected String joinUrl(String baseUrl, String path) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
        return normalizedBaseUrl + "/" + normalizedPath;
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            return "dish";
        }
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(normalized)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "type is invalid");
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
}
