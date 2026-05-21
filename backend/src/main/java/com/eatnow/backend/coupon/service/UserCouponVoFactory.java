package com.eatnow.backend.coupon.service;

import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.vo.UserCouponVo;
import org.springframework.stereotype.Component;

@Component
public class UserCouponVoFactory {

    public UserCouponVo from(UserCoupon coupon) {
        UserCouponVo vo = new UserCouponVo();
        vo.setId(coupon.getId());
        vo.setCouponName(coupon.getCouponName());
        vo.setDiscountType(coupon.getDiscountType());
        vo.setThresholdAmount(coupon.getThresholdAmount());
        vo.setDiscountAmount(coupon.getDiscountAmount());
        vo.setDiscountRate(coupon.getDiscountRate());
        vo.setScopeType(coupon.getScopeType());
        vo.setScopeMerchantId(coupon.getScopeMerchantId());
        vo.setScopeDishId(coupon.getScopeDishId());
        vo.setStatus(coupon.getStatus());
        vo.setSourceType(coupon.getSourceType());
        vo.setSourceLotteryRecordId(coupon.getSourceLotteryRecordId());
        vo.setOrderId(coupon.getOrderId());
        vo.setReceivedAt(coupon.getReceivedAt());
        vo.setExpireAt(coupon.getExpireAt());
        vo.setUsedAt(coupon.getUsedAt());
        return vo;
    }
}
