package com.eatnow.backend.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderPreviewRequest {

    @NotNull
    private Long dishId;

    @Min(1)
    private Integer quantity = 1;

    private Long userCouponId;
}
