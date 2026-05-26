package com.eatnow.backend.coupon.service;

import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.coupon.entity.CouponDrawPoolItem;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.IntUnaryOperator;

@Component
public class CouponDrawSelector {

    public CouponDrawPoolItem select(List<CouponDrawPoolItem> items, IntUnaryOperator nextInt) {
        List<CouponDrawPoolItem> eligible = items.stream()
                .filter(item -> "ACTIVE".equals(item.getStatus()))
                .filter(item -> item.getWeight() != null && item.getWeight() > 0)
                .toList();
        int totalWeight = eligible.stream()
                .mapToInt(CouponDrawPoolItem::getWeight)
                .sum();
        if (totalWeight <= 0) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon draw pool is empty");
        }
        int ticket = nextInt.applyAsInt(totalWeight);
        int cursor = 0;
        for (CouponDrawPoolItem item : eligible) {
            cursor += item.getWeight();
            if (ticket < cursor) {
                return item;
            }
        }
        return eligible.get(eligible.size() - 1);
    }
}
