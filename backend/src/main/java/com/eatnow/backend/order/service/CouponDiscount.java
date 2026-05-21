package com.eatnow.backend.order.service;

import java.math.BigDecimal;

public record CouponDiscount(
        String discountType,
        BigDecimal thresholdAmount,
        BigDecimal discountAmount,
        BigDecimal discountRate
) {
}
