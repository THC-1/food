package com.eatnow.backend.coupon.vo;

import lombok.Data;

import java.util.List;

@Data
public class CouponExchangeCatalogVo {

    private Integer pointBalance;
    private List<CouponExchangeItemVo> items;
}
