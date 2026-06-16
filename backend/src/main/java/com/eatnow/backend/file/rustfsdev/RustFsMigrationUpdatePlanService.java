package com.eatnow.backend.file.rustfsdev;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RustFsMigrationUpdatePlanService {

    public static final String BACKUP_TABLE_NAME = "image_url_migration_backup";
    private static final String LOCAL_UPLOAD_PREFIX = "/uploads/";
    private static final String LOCALHOST_PREFIX = "http://localhost:8080";

    private final RustFsMigrationPreviewService previewService;
    private final RustFsDevProperties properties;

    public RustFsMigrationUpdatePlanVo plan() {
        RustFsMigrationPreviewVo preview = previewService.preview();
        List<RustFsMigrationUpdateMappingVo> mappings = preview.getCandidates().stream()
                .map(this::toMapping)
                .toList();
        int totalReferenceCount = mappings.stream()
                .mapToInt(RustFsMigrationUpdateMappingVo::getReferenceCount)
                .sum();
        List<String> scannedFields = mappings.stream()
                .flatMap(mapping -> mapping.getSourceFields().stream())
                .distinct()
                .sorted()
                .toList();
        return new RustFsMigrationUpdatePlanVo(
                BACKUP_TABLE_NAME,
                mappings.size(),
                totalReferenceCount,
                scannedFields,
                mappings
        );
    }

    private RustFsMigrationUpdateMappingVo toMapping(RustFsMigrationCandidateVo candidate) {
        return new RustFsMigrationUpdateMappingVo(
                candidate.getNormalizedUrl(),
                oldUrlVariants(candidate.getNormalizedUrl()),
                previewUrl(candidate.getObjectKey()),
                candidate.getObjectKey(),
                candidate.getReferenceCount(),
                candidate.getSourceFields()
        );
    }

    private List<String> oldUrlVariants(String normalizedOldUrl) {
        List<String> variants = new ArrayList<>();
        variants.add(normalizedOldUrl);
        if (normalizedOldUrl.startsWith(LOCAL_UPLOAD_PREFIX)) {
            variants.add(LOCALHOST_PREFIX + normalizedOldUrl);
        }
        return variants;
    }

    private String previewUrl(String objectKey) {
        return joinUrl(properties.getPreviewBasePath(), objectKey);
    }

    private String joinUrl(String baseUrl, String path) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        String normalizedPath = path.startsWith("/") ? path.substring(1) : path;
        return normalizedBaseUrl + "/" + normalizedPath;
    }
}
