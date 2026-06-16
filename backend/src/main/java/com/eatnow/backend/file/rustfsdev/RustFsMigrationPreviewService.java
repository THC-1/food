package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.config.StorageProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RustFsMigrationPreviewService {

    private static final String LOCALHOST_UPLOAD_PREFIX = "http://localhost:8080/uploads/";
    private static final String LOCAL_UPLOAD_PREFIX = "/uploads/";
    private static final String DEV_RUSTFS_PREVIEW_PREFIX = "/api/v1/dev/rustfs/preview/";
    private static final String ASSET_RUSTFS_PREVIEW_PREFIX = "/api/v1/assets/preview/";

    private final RustFsMigrationMapper migrationMapper;
    private final StorageProperties storageProperties;

    public RustFsMigrationPreviewVo preview() {
        List<RustFsMigrationImageReference> references = migrationMapper.selectImageReferences().stream()
                .filter(reference -> StringUtils.hasText(reference.getUrl()))
                .toList();
        Map<String, AggregatedUrl> aggregatedUrls = aggregateByNormalizedUrl(references);

        List<RustFsMigrationCandidateVo> candidates = new ArrayList<>();
        List<String> missingLocalUrls = new ArrayList<>();
        List<String> externalUrls = new ArrayList<>();
        List<String> rustfsUrls = new ArrayList<>();
        List<String> otherUrls = new ArrayList<>();

        Path uploadRoot = storageProperties.getLocal().getRoot().toAbsolutePath().normalize();
        for (AggregatedUrl aggregatedUrl : aggregatedUrls.values()) {
            String normalizedUrl = aggregatedUrl.normalizedUrl();
            if (normalizedUrl.startsWith(LOCAL_UPLOAD_PREFIX)) {
                Path localPath = resolveLocalPath(uploadRoot, normalizedUrl);
                if (localPath != null && Files.isRegularFile(localPath)) {
                    candidates.add(new RustFsMigrationCandidateVo(
                            normalizedUrl,
                            normalizedUrl.substring(LOCAL_UPLOAD_PREFIX.length()),
                            localPath.toString(),
                            fileSize(localPath),
                            aggregatedUrl.referenceCount(),
                            sortedSources(aggregatedUrl.sources())
                    ));
                } else {
                    missingLocalUrls.add(normalizedUrl);
                }
            } else if (isRustFsPreviewUrl(normalizedUrl)) {
                rustfsUrls.add(normalizedUrl);
            } else if (isHttpUrl(normalizedUrl)) {
                externalUrls.add(normalizedUrl);
            } else {
                otherUrls.add(normalizedUrl);
            }
        }

        candidates.sort(Comparator.comparing(RustFsMigrationCandidateVo::getNormalizedUrl));
        missingLocalUrls.sort(String::compareTo);
        externalUrls.sort(String::compareTo);
        rustfsUrls.sort(String::compareTo);
        otherUrls.sort(String::compareTo);

        return new RustFsMigrationPreviewVo(
                references.size(),
                aggregatedUrls.size(),
                candidates.size() + missingLocalUrls.size(),
                candidates.size(),
                missingLocalUrls.size(),
                externalUrls.size(),
                rustfsUrls.size(),
                otherUrls.size(),
                candidates,
                missingLocalUrls,
                externalUrls,
                rustfsUrls,
                otherUrls
        );
    }

    private Map<String, AggregatedUrl> aggregateByNormalizedUrl(List<RustFsMigrationImageReference> references) {
        Map<String, AggregatedUrl> aggregatedUrls = new LinkedHashMap<>();
        for (RustFsMigrationImageReference reference : references) {
            String normalizedUrl = normalizeUrl(reference.getUrl());
            aggregatedUrls.computeIfAbsent(normalizedUrl, AggregatedUrl::new)
                    .addSource(reference.getSource());
        }
        return aggregatedUrls;
    }

    private String normalizeUrl(String url) {
        String trimmed = url.trim();
        if (trimmed.startsWith(LOCALHOST_UPLOAD_PREFIX)) {
            return LOCAL_UPLOAD_PREFIX + trimmed.substring(LOCALHOST_UPLOAD_PREFIX.length());
        }
        return trimmed;
    }

    private Path resolveLocalPath(Path uploadRoot, String normalizedUrl) {
        String relativePath = normalizedUrl.substring(LOCAL_UPLOAD_PREFIX.length()).replace('/', Path.of("a").getFileSystem().getSeparator().charAt(0));
        Path localPath = uploadRoot.resolve(relativePath).normalize();
        if (!localPath.startsWith(uploadRoot)) {
            return null;
        }
        return localPath;
    }

    private long fileSize(Path localPath) {
        try {
            return Files.size(localPath);
        } catch (Exception exception) {
            return -1;
        }
    }

    private boolean isHttpUrl(String url) {
        return url.startsWith("http://") || url.startsWith("https://");
    }

    private boolean isRustFsPreviewUrl(String url) {
        return url.startsWith(DEV_RUSTFS_PREVIEW_PREFIX) || url.startsWith(ASSET_RUSTFS_PREVIEW_PREFIX);
    }

    private List<String> sortedSources(Set<String> sources) {
        return sources.stream()
                .filter(StringUtils::hasText)
                .sorted()
                .toList();
    }

    private static class AggregatedUrl {

        private final String normalizedUrl;
        private int referenceCount;
        private final Set<String> sources = new LinkedHashSet<>();

        AggregatedUrl(String normalizedUrl) {
            this.normalizedUrl = normalizedUrl;
        }

        void addSource(String source) {
            referenceCount++;
            sources.add(source);
        }

        String normalizedUrl() {
            return normalizedUrl;
        }

        int referenceCount() {
            return referenceCount;
        }

        Set<String> sources() {
            return sources;
        }
    }
}
