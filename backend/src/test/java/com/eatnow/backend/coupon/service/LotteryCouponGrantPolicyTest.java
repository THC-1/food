package com.eatnow.backend.coupon.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class LotteryCouponGrantPolicyTest {

    @Test
    void createsDefaultLotteryCouponWithSevenDayExpiry() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-20T04:00:00Z"), ZoneId.of("Asia/Shanghai"));
        LotteryCouponGrantPolicy policy = new LotteryCouponGrantPolicy(clock);

        LotteryCouponGrant grant = policy.defaultGrant(88L);

        assertThat(grant.name()).isEqualTo("Lottery meal coupon");
        assertThat(grant.discountType()).isEqualTo("AMOUNT");
        assertThat(grant.thresholdAmount()).isEqualByComparingTo("12.00");
        assertThat(grant.discountAmount()).isEqualByComparingTo("3.00");
        assertThat(grant.sourceLotteryRecordId()).isEqualTo(88L);
        assertThat(grant.expireAt()).isEqualTo(LocalDateTime.of(2026, 5, 27, 12, 0));
    }
}
