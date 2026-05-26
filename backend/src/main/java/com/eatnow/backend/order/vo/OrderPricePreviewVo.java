package com.eatnow.backend.order.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderPricePreviewVo {

    private Long dishId;
    private Long merchantId;
    private String dishName;
    private String merchantName;
    private String canteenName;
    private BigDecimal unitPrice;
    private Integer quantity;
    private Long userCouponId;
    private String couponName;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
}
