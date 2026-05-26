package com.eatnow.backend.coupon.service;

import com.eatnow.backend.coupon.entity.CouponTemplate;
import com.eatnow.backend.coupon.entity.UserCoupon;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CouponTemplateIssuer {

    public UserCoupon issue(Long userId, CouponTemplate template, String sourceType, LocalDateTime now) {
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setTemplateId(template.getId());
        coupon.setCouponName(template.getTemplateName());
        coupon.setDiscountType(template.getDiscountType());
        coupon.setThresholdAmount(template.getThresholdAmount());
        coupon.setDiscountAmount(template.getDiscountAmount());
        coupon.setDiscountRate(template.getDiscountRate());
        coupon.setScopeType(template.getScopeType());
        coupon.setScopeMerchantId(template.getScopeMerchantId());
        coupon.setScopeDishId(template.getScopeDishId());
        coupon.setStatus("UNUSED");
        coupon.setSourceType(sourceType);
        coupon.setReceivedAt(now);
        coupon.setExpireAt(now.plusDays(template.getValidDays()));
        return coupon;
    }
}
