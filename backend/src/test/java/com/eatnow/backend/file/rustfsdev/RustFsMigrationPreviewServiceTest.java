package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.config.StorageProperties;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RustFsMigrationPreviewServiceTest {

    @Test
    void previewDeduplicatesLocalFilesAndSeparatesExternalUrls() throws Exception {
        Path uploadRoot = Files.createTempDirectory(Path.of("target"), "rustfs-preview-").toAbsolutePath().normalize();
        Path dishFile = uploadRoot.resolve("dish/20260615/noodle.png");
        Files.createDirectories(dishFile.getParent());
        Files.writeString(dishFile, "image-bytes");

        RustFsMigrationMapper mapper = mock(RustFsMigrationMapper.class);
        when(mapper.selectImageReferences()).thenReturn(List.of(
                reference("dish.cover_image_url", "/uploads/dish/20260615/noodle.png"),
                reference("dish_image.image_url", "http://localhost:8080/uploads/dish/20260615/noodle.png"),
                reference("merchant.logo_url", "https://example.com/logo.png"),
                reference("dish_image.image_url", "/uploads/dish/20260615/missing.png"),
                reference("dish.cover_image_url", "/api/v1/dev/rustfs/preview/dish/20260615/already.png"),
                reference("dish.cover_image_url", "/api/v1/assets/preview/dish/20260615/promoted.png"),
                reference("student_post.cover_image_url", "")
        ));

        RustFsMigrationPreviewService service = new RustFsMigrationPreviewService(mapper, storageProperties(uploadRoot));

        RustFsMigrationPreviewVo result = service.preview();

        assertThat(result.getTotalReferences()).isEqualTo(6);
        assertThat(result.getDistinctUrlCount()).isEqualTo(5);
        assertThat(result.getLocalPhysicalFileCount()).isEqualTo(2);
        assertThat(result.getExistingLocalFileCount()).isEqualTo(1);
        assertThat(result.getMissingLocalFileCount()).isEqualTo(1);
        assertThat(result.getExternalUrlCount()).isEqualTo(1);
        assertThat(result.getRustfsUrlCount()).isEqualTo(2);
        assertThat(result.getCandidates()).hasSize(1);
        RustFsMigrationCandidateVo candidate = result.getCandidates().get(0);
        assertThat(candidate.getNormalizedUrl()).isEqualTo("/uploads/dish/20260615/noodle.png");
        assertThat(candidate.getObjectKey()).isEqualTo("dish/20260615/noodle.png");
        assertThat(candidate.getReferenceCount()).isEqualTo(2);
        assertThat(candidate.getSourceFields()).containsExactlyInAnyOrder("dish.cover_image_url", "dish_image.image_url");
        assertThat(candidate.getSize()).isEqualTo(11);
        assertThat(result.getMissingLocalUrls()).containsExactly("/uploads/dish/20260615/missing.png");
        assertThat(result.getExternalUrls()).containsExactly("https://example.com/logo.png");
        assertThat(result.getRustfsUrls()).containsExactly(
                "/api/v1/assets/preview/dish/20260615/promoted.png",
                "/api/v1/dev/rustfs/preview/dish/20260615/already.png"
        );
    }

    private RustFsMigrationImageReference reference(String source, String url) {
        RustFsMigrationImageReference reference = new RustFsMigrationImageReference();
        reference.setSource(source);
        reference.setUrl(url);
        return reference;
    }

    private StorageProperties storageProperties(Path uploadRoot) {
        StorageProperties properties = new StorageProperties();
        properties.getLocal().setRoot(uploadRoot);
        return properties;
    }
}
