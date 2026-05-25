package com.eatnow.backend.vector;

import com.eatnow.backend.common.result.ApiResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/v1/dev/vector/dishes")
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "eatnow.vector", name = "dev-endpoints-enabled", havingValue = "true")
public class DishVectorDevController {

    private final DishVectorSearchService searchService;

    @GetMapping("/search")
    public ApiResponse<List<DishVectorSearchResult>> search(
            @RequestParam("q") @NotBlank(message = "q must not be blank") String query,
            @RequestParam(required = false) @Min(1) @Max(50) Integer limit
    ) {
        return ApiResponse.success(searchService.search(query, limit));
    }
}
