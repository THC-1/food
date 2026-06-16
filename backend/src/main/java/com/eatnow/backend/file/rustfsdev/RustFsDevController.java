package com.eatnow.backend.file.rustfsdev;

import com.eatnow.backend.common.result.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1/dev/rustfs")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class RustFsDevController {

    private final RustFsDevImageService rustFsDevImageService;
    private final RustFsMigrationPreviewService migrationPreviewService;
    private final RustFsMigrationSampleUploadService migrationSampleUploadService;
    private final RustFsMigrationUpdatePlanService migrationUpdatePlanService;
    private final RustFsMigrationBackupService migrationBackupService;
    private final RustFsMigrationApplyService migrationApplyService;
    private final RustFsMigrationRollbackService migrationRollbackService;
    private final RustFsPreviewPathPromotionService previewPathPromotionService;

    @PostMapping("/upload-image")
    public ApiResponse<RustFsDevUploadImageVo> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String type
    ) {
        return ApiResponse.success(rustFsDevImageService.uploadImage(file, type));
    }

    @GetMapping("/migration-preview")
    public ApiResponse<RustFsMigrationPreviewVo> migrationPreview() {
        return ApiResponse.success(migrationPreviewService.preview());
    }

    @GetMapping("/migration-update-plan")
    public ApiResponse<RustFsMigrationUpdatePlanVo> migrationUpdatePlan() {
        return ApiResponse.success(migrationUpdatePlanService.plan());
    }

    @PostMapping("/migration-backup")
    public ApiResponse<RustFsMigrationBackupVo> migrationBackup() {
        return ApiResponse.success(migrationBackupService.backup());
    }

    @PostMapping("/migration-apply")
    public ApiResponse<RustFsMigrationApplyVo> migrationApply() {
        return ApiResponse.success(migrationApplyService.apply());
    }

    @PostMapping("/migration-rollback")
    public ApiResponse<RustFsMigrationRollbackVo> migrationRollback() {
        return ApiResponse.success(migrationRollbackService.rollback());
    }

    @PostMapping("/migration-promote-preview-path")
    public ApiResponse<RustFsPreviewPathPromotionVo> promotePreviewPath() {
        return ApiResponse.success(previewPathPromotionService.promote());
    }

    @PostMapping("/migration-sample-upload")
    public ApiResponse<RustFsMigrationSampleUploadVo> migrationSampleUpload(
            @RequestParam(required = false) Integer limit
    ) {
        return ApiResponse.success(migrationSampleUploadService.uploadSample(limit));
    }

    @PostMapping("/migration-upload-all")
    public ApiResponse<RustFsMigrationSampleUploadVo> migrationUploadAll() {
        return ApiResponse.success(migrationSampleUploadService.uploadAll());
    }

    @GetMapping("/preview/**")
    public ResponseEntity<InputStreamResource> preview(HttpServletRequest request) {
        String objectKey = extractObjectKey(request);
        RustFsDevImageObject imageObject = rustFsDevImageService.preview(objectKey);
        String contentType = imageObject.contentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : imageObject.contentType();
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline");
        if (imageObject.size() >= 0) {
            response.contentLength(imageObject.size());
        }
        return response.body(new InputStreamResource(imageObject.inputStream()));
    }

    private String extractObjectKey(HttpServletRequest request) {
        String path = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
        String prefix = "/api/v1/dev/rustfs/preview/";
        if (path == null || !path.startsWith(prefix)) {
            return "";
        }
        return UriUtils.decode(path.substring(prefix.length()), StandardCharsets.UTF_8);
    }
}
