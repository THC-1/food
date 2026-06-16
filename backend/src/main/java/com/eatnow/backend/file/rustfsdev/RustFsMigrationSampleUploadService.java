package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RustFsMigrationSampleUploadService {

    private static final int DEFAULT_LIMIT = 3;
    private static final int MAX_LIMIT = 10;

    private final RustFsMigrationPreviewService previewService;
    private final RustFsDevProperties properties;
    private final RustFsDevStorageClient storageClient;

    public RustFsMigrationSampleUploadVo uploadSample(Integer requestedLimit) {
        int limit = normalizeLimit(requestedLimit);
        List<RustFsMigrationCandidateVo> candidates = previewService.preview().getCandidates();
        return uploadCandidates(candidates, limit);
    }

    public RustFsMigrationSampleUploadVo uploadAll() {
        List<RustFsMigrationCandidateVo> candidates = previewService.preview().getCandidates();
        return uploadCandidates(candidates, candidates.size());
    }

    private RustFsMigrationSampleUploadVo uploadCandidates(List<RustFsMigrationCandidateVo> candidates, int limit) {
        List<RustFsMigrationUploadedItemVo> results = new ArrayList<>();
        int uploadedCount = 0;
        int failedCount = 0;

        for (RustFsMigrationCandidateVo candidate : candidates.stream().limit(limit).toList()) {
            try {
                uploadCandidate(candidate);
                uploadedCount++;
                results.add(new RustFsMigrationUploadedItemVo(
                        candidate.getNormalizedUrl(),
                        candidate.getObjectKey(),
                        previewUrl(candidate.getObjectKey()),
                        contentType(candidate.getLocalPath()),
                        candidate.getSize(),
                        "UPLOADED",
                        null
                ));
            } catch (Exception exception) {
                failedCount++;
                results.add(new RustFsMigrationUploadedItemVo(
                        candidate.getNormalizedUrl(),
                        candidate.getObjectKey(),
                        previewUrl(candidate.getObjectKey()),
                        contentType(candidate.getLocalPath()),
                        candidate.getSize(),
                        "FAILED",
                        exception.getMessage()
                ));
            }
        }

        int skippedCount = Math.max(candidates.size() - results.size(), 0);
        return new RustFsMigrationSampleUploadVo(limit, uploadedCount, failedCount, skippedCount, results);
    }

    private void uploadCandidate(RustFsMigrationCandidateVo candidate) {
        Path localPath = Path.of(candidate.getLocalPath()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(localPath)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "local image file does not exist");
        }
        try (InputStream inputStream = Files.newInputStream(localPath)) {
            storageClient.putObject(
                    properties.getBucket(),
                    candidate.getObjectKey(),
                    inputStream,
                    Files.size(localPath),
                    contentType(candidate.getLocalPath())
            );
        } catch (BusinessException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload migration sample", exception);
        }
    }

    private int normalizeLimit(Integer requestedLimit) {
        if (requestedLimit == null) {
            return DEFAULT_LIMIT;
        }
        if (requestedLimit < 1 || requestedLimit > MAX_LIMIT) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "limit must be between 1 and " + MAX_LIMIT);
        }
        return requestedLimit;
    }

    private String previewUrl(String objectKey) {
        return joinUrl(properties.getPreviewBasePath(), objectKey);
    }

    private String contentType(String localPath) {
        try {
            String probed = Files.probeContentType(Path.of(localPath));
            if (StringUtils.hasText(probed)) {
                return probed;
            }
        } catch (Exception ignored) {
        }
        String lower = localPath.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        return "application/octet-stream";
    }

    private String joinUrl(String baseUrl, String path) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
        return normalizedBaseUrl + "/" + normalizedPath;
    }
}
