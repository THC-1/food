package com.eatnow.backend.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OrderCreateRequest {

    @NotNull
    private Long dishId;

    @Min(1)
    private Integer quantity = 1;

    private Long userCouponId;

    private Long sourceLotteryRecordId;

    @Size(max = 255)
    private String remark;
}
