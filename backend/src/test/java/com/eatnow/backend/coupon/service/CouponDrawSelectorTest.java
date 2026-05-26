package com.eatnow.backend.coupon.service;

import com.eatnow.backend.coupon.entity.CouponDrawPoolItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CouponDrawSelectorTest {

    private final CouponDrawSelector selector = new CouponDrawSelector();

    @Test
    void selectsOnlyActiveItemsWithPositiveWeight() {
        CouponDrawPoolItem ignored = item(1L, "ACTIVE", 0);
        CouponDrawPoolItem disabled = item(2L, "INACTIVE", 100);
        CouponDrawPoolItem prize = item(3L, "ACTIVE", 10);

        CouponDrawPoolItem selected = selector.select(List.of(ignored, disabled, prize), bound -> 0);

        assertThat(selected.getId()).isEqualTo(3L);
    }

    private CouponDrawPoolItem item(Long id, String status, int weight) {
        CouponDrawPoolItem item = new CouponDrawPoolItem();
        item.setId(id);
        item.setStatus(status);
        item.setWeight(weight);
        return item;
    }
}
