package com.eatnow.backend.order.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class OrderPriceCalculator {

    private static final String DISCOUNT_TYPE_AMOUNT = "AMOUNT";
    private static final String DISCOUNT_TYPE_PERCENT = "PERCENT";

    public OrderPriceCalculation calculate(BigDecimal unitPrice, Integer quantity, CouponDiscount coupon) {
        BigDecimal normalizedUnitPrice = normalize(unitPrice);
        int normalizedQuantity = quantity == null || quantity < 1 ? 1 : quantity;
        BigDecimal originalAmount = normalizedUnitPrice.multiply(BigDecimal.valueOf(normalizedQuantity)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discountAmount = calculateDiscount(originalAmount, coupon);
        BigDecimal payAmount = originalAmount.subtract(discountAmount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        return new OrderPriceCalculation(originalAmount, discountAmount, payAmount);
    }

    private BigDecimal calculateDiscount(BigDecimal originalAmount, CouponDiscount coupon) {
        if (coupon == null || originalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal threshold = normalize(coupon.thresholdAmount());
        if (originalAmount.compareTo(threshold) < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal discount;
        if (DISCOUNT_TYPE_PERCENT.equalsIgnoreCase(coupon.discountType()) && coupon.discountRate() != null) {
            discount = originalAmount.multiply(BigDecimal.ONE.subtract(coupon.discountRate()));
        } else if (DISCOUNT_TYPE_AMOUNT.equalsIgnoreCase(coupon.discountType()) && coupon.discountAmount() != null) {
            discount = coupon.discountAmount();
        } else {
            discount = BigDecimal.ZERO;
        }
        return discount.max(BigDecimal.ZERO).min(originalAmount).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal normalize(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(2, RoundingMode.HALF_UP);
    }
}
