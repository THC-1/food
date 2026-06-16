package com.eatnow.backend.file.controller;

import com.eatnow.backend.file.rustfsdev.RustFsDevImageObject;
import com.eatnow.backend.file.rustfsdev.RustFsDevImageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1/assets")
@RequiredArgsConstructor
public class RustFsAssetController {

    private static final String PREVIEW_PREFIX = "/api/v1/assets/preview/";

    private final RustFsDevImageService rustFsDevImageService;

    @GetMapping("/preview/**")
    public ResponseEntity<InputStreamResource> preview(HttpServletRequest request) {
        String objectKey = extractObjectKey(request);
        RustFsDevImageObject imageObject = rustFsDevImageService.preview(objectKey);
        String contentType = imageObject.contentType() == null
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : imageObject.contentType();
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
        if (path == null || !path.startsWith(PREVIEW_PREFIX)) {
            return "";
        }
        return UriUtils.decode(path.substring(PREVIEW_PREFIX.length()), StandardCharsets.UTF_8);
    }
}
