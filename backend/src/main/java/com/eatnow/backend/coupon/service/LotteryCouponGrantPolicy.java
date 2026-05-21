package com.eatnow.backend.coupon.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

public class LotteryCouponGrantPolicy {

    private final Clock clock;

    public LotteryCouponGrantPolicy() {
        this(Clock.systemDefaultZone());
    }

    public LotteryCouponGrantPolicy(Clock clock) {
        this.clock = clock;
    }

    public LotteryCouponGrant defaultGrant(Long lotteryRecordId) {
        return new LotteryCouponGrant(
                "Lottery meal coupon",
                "AMOUNT",
                new BigDecimal("12.00"),
                new BigDecimal("3.00"),
                null,
                lotteryRecordId,
                LocalDateTime.now(clock).plusDays(7)
        );
    }
}
