package com.eatnow.backend.file.controller;

import com.eatnow.backend.file.rustfsdev.RustFsDevImageObject;
import com.eatnow.backend.file.rustfsdev.RustFsDevImageService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.servlet.HandlerMapping;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RustFsAssetControllerTest {

    private final RustFsDevImageService imageService = mock(RustFsDevImageService.class);
    private final RustFsAssetController controller = new RustFsAssetController(imageService);

    @Test
    void previewStreamsRustFsObjectFromStableAssetPath() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(
                HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
                "/api/v1/assets/preview/dish/20260615/noodle.png"
        );
        when(imageService.preview("dish/20260615/noodle.png"))
                .thenReturn(new RustFsDevImageObject(
                        "dish/20260615/noodle.png",
                        "image/png",
                        11,
                        new ByteArrayInputStream("image-bytes".getBytes())
                ));

        ResponseEntity<InputStreamResource> response = controller.preview(request);

        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/png");
        assertThat(response.getHeaders().getContentLength()).isEqualTo(11);
        assertThat(response.getBody().getInputStream().readAllBytes()).isEqualTo("image-bytes".getBytes());
        verify(imageService).preview("dish/20260615/noodle.png");
    }

    @Test
    void previewDecodesUrlEncodedObjectKeyBeforeReadingRustFsObject() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(
                HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE,
                "/api/v1/assets/preview/dish/20260506/%E7%89%9B%E8%82%89%E8%83%BD%E9%87%8F%E7%A2%97.png"
        );
        when(imageService.preview("dish/20260506/牛肉能量碗.png"))
                .thenReturn(new RustFsDevImageObject(
                        "dish/20260506/牛肉能量碗.png",
                        "image/png",
                        11,
                        new ByteArrayInputStream("image-bytes".getBytes())
                ));

        ResponseEntity<InputStreamResource> response = controller.preview(request);

        assertThat(response.getHeaders().getContentType().toString()).isEqualTo("image/png");
        verify(imageService).preview("dish/20260506/牛肉能量碗.png");
    }
}
