package com.eatnow.backend.coupon.vo;

import lombok.Data;

@Data
public class CouponExchangeResultVo {

    private UserCouponVo coupon;
    private Integer pointBalance;
}
