package com.eatnow.backend.order.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrderPriceCalculatorTest {

    private final OrderPriceCalculator calculator = new OrderPriceCalculator();

    @Test
    void amountCouponRequiresThresholdAndCapsDiscountAtOriginalAmount() {
        OrderPriceCalculation result = calculator.calculate(
                new BigDecimal("12.00"),
                1,
                new CouponDiscount(
                        "AMOUNT",
                        new BigDecimal("10.00"),
                        new BigDecimal("20.00"),
                        null
                )
        );

        assertThat(result.originalAmount()).isEqualByComparingTo("12.00");
        assertThat(result.discountAmount()).isEqualByComparingTo("12.00");
        assertThat(result.payAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void amountCouponIsIgnoredWhenThresholdIsNotReached() {
        OrderPriceCalculation result = calculator.calculate(
                new BigDecimal("9.90"),
                1,
                new CouponDiscount(
                        "AMOUNT",
                        new BigDecimal("10.00"),
                        new BigDecimal("3.00"),
                        null
                )
        );

        assertThat(result.originalAmount()).isEqualByComparingTo("9.90");
        assertThat(result.discountAmount()).isEqualByComparingTo("0.00");
        assertThat(result.payAmount()).isEqualByComparingTo("9.90");
    }

    @Test
    void percentCouponUsesRateAgainstOriginalAmount() {
        OrderPriceCalculation result = calculator.calculate(
                new BigDecimal("18.00"),
                2,
                new CouponDiscount(
                        "PERCENT",
                        BigDecimal.ZERO,
                        null,
                        new BigDecimal("0.80")
                )
        );

        assertThat(result.originalAmount()).isEqualByComparingTo("36.00");
        assertThat(result.discountAmount()).isEqualByComparingTo("7.20");
        assertThat(result.payAmount()).isEqualByComparingTo("28.80");
    }
}
