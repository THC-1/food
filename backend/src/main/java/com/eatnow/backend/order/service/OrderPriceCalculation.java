package com.eatnow.backend.order.service;

import java.math.BigDecimal;

public record OrderPriceCalculation(
        BigDecimal originalAmount,
        BigDecimal discountAmount,
        BigDecimal payAmount
) {
}
