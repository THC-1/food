package com.eatnow.backend.coupon.vo;

import lombok.Data;

import java.util.List;

@Data
public class CouponDrawHomeVo {

    private Boolean canDrawToday;
    private CouponDrawResultVo todayResult;
    private Integer pointBalance;
    private List<CouponExchangePreviewVo> exchangePreview;
}
