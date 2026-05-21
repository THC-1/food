package com.eatnow.backend.file.service;

import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.config.StorageProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@ConditionalOnProperty(prefix = "eatnow.storage", name = "type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageService extends AbstractFileUploadService {

    private final StorageProperties properties;
    private final Path root;

    public LocalFileStorageService(StorageProperties properties) {
        if (!properties.isLocal()) {
            throw new IllegalStateException("Local storage requires eatnow.storage.type=local");
        }
        this.properties = properties;
        this.root = properties.getLocal().getRoot().toAbsolutePath().normalize();
    }

    @Override
    protected void store(MultipartFile file, String objectKey) {
        Path targetFile = root.resolve(objectKey).normalize();
        if (!targetFile.startsWith(root)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "image filename is invalid");
        }

        try {
            Files.createDirectories(targetFile.getParent());
            file.transferTo(targetFile);
        } catch (IOException exception) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload image", exception);
        }
    }

    @Override
    protected String publicUrl(String objectKey) {
        String path = "/uploads/" + objectKey;
        if (!StringUtils.hasText(properties.getPublicBaseUrl())) {
            return path;
        }
        return joinUrl(properties.getPublicBaseUrl(), path);
    }
}
