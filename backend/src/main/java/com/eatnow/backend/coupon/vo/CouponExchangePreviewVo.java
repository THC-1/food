package com.eatnow.backend.coupon.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CouponExchangePreviewVo {

    private Long id;
    private String couponName;
    private String discountType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private Integer validDays;
    private Integer pointCost;
}
