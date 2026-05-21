package com.eatnow.backend.coupon.service;

import com.eatnow.backend.coupon.entity.CouponTemplate;
import com.eatnow.backend.coupon.entity.UserCoupon;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class CouponTemplateIssuerTest {

    private final CouponTemplateIssuer issuer = new CouponTemplateIssuer();

    @Test
    void issuesTemplateBackedCouponWithDrawSource() {
        CouponTemplate template = new CouponTemplate();
        template.setId(9L);
        template.setTemplateName("Daily lucky 5");
        template.setDiscountType("AMOUNT");
        template.setThresholdAmount(new BigDecimal("20.00"));
        template.setDiscountAmount(new BigDecimal("5.00"));
        template.setScopeType("ALL");
        template.setValidDays(7);

        UserCoupon coupon = issuer.issue(3L, template, "COUPON_DRAW", LocalDateTime.of(2026, 5, 21, 12, 0));

        assertThat(coupon.getUserId()).isEqualTo(3L);
        assertThat(coupon.getTemplateId()).isEqualTo(9L);
        assertThat(coupon.getCouponName()).isEqualTo("Daily lucky 5");
        assertThat(coupon.getSourceType()).isEqualTo("COUPON_DRAW");
        assertThat(coupon.getExpireAt()).isEqualTo(LocalDateTime.of(2026, 5, 28, 12, 0));
    }
}
