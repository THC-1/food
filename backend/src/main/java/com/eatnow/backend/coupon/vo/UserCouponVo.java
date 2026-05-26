package com.eatnow.backend.coupon.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class UserCouponVo {

    private Long id;
    private String couponName;
    private String discountType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private String scopeType;
    private Long scopeMerchantId;
    private Long scopeDishId;
    private String status;
    private String sourceType;
    private Long sourceLotteryRecordId;
    private Long orderId;
    private LocalDateTime receivedAt;
    private LocalDateTime expireAt;
    private LocalDateTime usedAt;
}
