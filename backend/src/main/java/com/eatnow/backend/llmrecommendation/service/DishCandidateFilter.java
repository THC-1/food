package com.eatnow.backend.llmrecommendation.service;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
public class DishCandidateFilter {

    private Long canteenId;
    private Long stallId;
    private Long merchantId;
    private Long categoryId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    @Builder.Default
    private List<Long> tagIds = new ArrayList<>();

    @Builder.Default
    private List<String> dietaryExclusions = new ArrayList<>();
}
