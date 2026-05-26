package com.eatnow.backend.order.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DishOrderSnapshotVo {

    private Long dishId;
    private Long merchantId;
    private String dishName;
    private String merchantName;
    private String canteenName;
    private BigDecimal price;
    private String coverImageUrl;
}
