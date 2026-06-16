package com.eatnow.backend.file.rustfsdev;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationSampleUploadServiceTest {

    @Test
    void uploadSampleUploadsLimitedCandidatesAndReturnsMappingsWithoutDatabaseUpdate() throws Exception {
        Path uploadRoot = Files.createTempDirectory(Path.of("target"), "rustfs-sample-").toAbsolutePath().normalize();
        Path firstFile = uploadRoot.resolve("dish/20260615/first.png");
        Path secondFile = uploadRoot.resolve("dish/20260615/second.jpg");
        Files.createDirectories(firstFile.getParent());
        Files.writeString(firstFile, "first-image");
        Files.writeString(secondFile, "second-image");

        RustFsMigrationPreviewService previewService = mock(RustFsMigrationPreviewService.class);
        when(previewService.preview()).thenReturn(new RustFsMigrationPreviewVo(
                2,
                2,
                2,
                2,
                0,
                0,
                0,
                0,
                List.of(
                        candidate("/uploads/dish/20260615/first.png", "dish/20260615/first.png", firstFile),
                        candidate("/uploads/dish/20260615/second.jpg", "dish/20260615/second.jpg", secondFile)
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        ));
        RustFsDevProperties properties = new RustFsDevProperties();
        properties.setBucket("chidian-assets");
        RecordingStorageClient storageClient = new RecordingStorageClient();
        RustFsMigrationSampleUploadService service = new RustFsMigrationSampleUploadService(
                previewService,
                properties,
                storageClient
        );

        RustFsMigrationSampleUploadVo result = service.uploadSample(1);

        assertThat(result.getRequestedLimit()).isEqualTo(1);
        assertThat(result.getUploadedCount()).isEqualTo(1);
        assertThat(result.getSkippedCount()).isEqualTo(1);
        assertThat(storageClient.uploads).containsExactly("chidian-assets|dish/20260615/first.png|image/png|first-image");
        assertThat(result.getResults()).hasSize(1);
        RustFsMigrationUploadedItemVo item = result.getResults().get(0);
        assertThat(item.getOldUrl()).isEqualTo("/uploads/dish/20260615/first.png");
        assertThat(item.getObjectKey()).isEqualTo("dish/20260615/first.png");
        assertThat(item.getPreviewUrl()).isEqualTo("/api/v1/assets/preview/dish/20260615/first.png");
        assertThat(item.getStatus()).isEqualTo("UPLOADED");
    }

    @Test
    void uploadAllUploadsEveryCandidate() throws Exception {
        Path uploadRoot = Files.createTempDirectory(Path.of("target"), "rustfs-all-").toAbsolutePath().normalize();
        Path firstFile = uploadRoot.resolve("dish/20260615/first.png");
        Path secondFile = uploadRoot.resolve("post/20260615/second.jpg");
        Files.createDirectories(firstFile.getParent());
        Files.createDirectories(secondFile.getParent());
        Files.writeString(firstFile, "first-image");
        Files.writeString(secondFile, "second-image");

        RustFsMigrationPreviewService previewService = mock(RustFsMigrationPreviewService.class);
        when(previewService.preview()).thenReturn(new RustFsMigrationPreviewVo(
                2,
                2,
                2,
                2,
                0,
                0,
                0,
                0,
                List.of(
                        candidate("/uploads/dish/20260615/first.png", "dish/20260615/first.png", firstFile),
                        candidate("/uploads/post/20260615/second.jpg", "post/20260615/second.jpg", secondFile)
                ),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        ));
        RustFsDevProperties properties = new RustFsDevProperties();
        properties.setBucket("chidian-assets");
        RecordingStorageClient storageClient = new RecordingStorageClient();
        RustFsMigrationSampleUploadService service = new RustFsMigrationSampleUploadService(
                previewService,
                properties,
                storageClient
        );

        RustFsMigrationSampleUploadVo result = service.uploadAll();

        assertThat(result.getRequestedLimit()).isEqualTo(2);
        assertThat(result.getUploadedCount()).isEqualTo(2);
        assertThat(result.getSkippedCount()).isZero();
        assertThat(storageClient.uploads).containsExactly(
                "chidian-assets|dish/20260615/first.png|image/png|first-image",
                "chidian-assets|post/20260615/second.jpg|image/jpeg|second-image"
        );
        assertThat(result.getResults())
                .extracting(RustFsMigrationUploadedItemVo::getOldUrl)
                .containsExactly("/uploads/dish/20260615/first.png", "/uploads/post/20260615/second.jpg");
    }

    private RustFsMigrationCandidateVo candidate(String normalizedUrl, String objectKey, Path file) throws Exception {
        return new RustFsMigrationCandidateVo(
                normalizedUrl,
                objectKey,
                file.toString(),
                Files.size(file),
                1,
                List.of("dish_image.image_url")
        );
    }

    private static class RecordingStorageClient implements RustFsDevStorageClient {

        private final List<String> uploads = new java.util.ArrayList<>();

        @Override
        public void putObject(String bucket, String objectKey, InputStream inputStream, long size, String contentType) {
            try {
                uploads.add(bucket + "|" + objectKey + "|" + contentType + "|" + new String(inputStream.readAllBytes()));
            } catch (Exception exception) {
                throw new IllegalStateException(exception);
            }
        }

        @Override
        public RustFsDevImageObject getObject(String bucket, String objectKey) {
            return new RustFsDevImageObject(objectKey, "image/png", 0, new ByteArrayInputStream(new byte[0]));
        }
    }
}
