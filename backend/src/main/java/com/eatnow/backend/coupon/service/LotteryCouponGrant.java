package com.eatnow.backend.coupon.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LotteryCouponGrant(
        String name,
        String discountType,
        BigDecimal thresholdAmount,
        BigDecimal discountAmount,
        BigDecimal discountRate,
        Long sourceLotteryRecordId,
        LocalDateTime expireAt
) {
}
