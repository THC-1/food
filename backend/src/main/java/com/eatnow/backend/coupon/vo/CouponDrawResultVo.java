package com.eatnow.backend.coupon.vo;

import lombok.Data;

@Data
public class CouponDrawResultVo {

    private Long recordId;
    private String resultType;
    private Integer pointAmount;
    private Integer pointBalance;
    private UserCouponVo coupon;

    public static CouponDrawResultVo pointCompensation(Long recordId, Integer pointAmount, Integer pointBalance) {
        CouponDrawResultVo vo = new CouponDrawResultVo();
        vo.setRecordId(recordId);
        vo.setResultType("POINT_COMPENSATION");
        vo.setPointAmount(pointAmount);
        vo.setPointBalance(pointBalance);
        return vo;
    }

    public static CouponDrawResultVo coupon(Long recordId, UserCouponVo coupon) {
        CouponDrawResultVo vo = new CouponDrawResultVo();
        vo.setRecordId(recordId);
        vo.setResultType("COUPON");
        vo.setCoupon(coupon);
        return vo;
    }
}
