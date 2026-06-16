package com.eatnow.backend.dish.vo;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DishListVoTest {

    @Test
    void carriesPlaceNamesForHomepageCards() {
        DishListVo dish = new DishListVo();

        dish.setCanteenName("川渝小馆");
        dish.setStallName("晚安店");
        dish.setMerchantName("重庆辣子鸡");

        assertThat(dish.getCanteenName()).isEqualTo("川渝小馆");
        assertThat(dish.getStallName()).isEqualTo("晚安店");
        assertThat(dish.getMerchantName()).isEqualTo("重庆辣子鸡");
    }

    @Test
    void carriesCoverImageUrlForListCards() {
        DishListVo dish = new DishListVo();

        dish.setCoverImageUrl("/api/v1/assets/preview/dish/20260506/example.png");

        assertThat(dish.getCoverImageUrl()).isEqualTo("/api/v1/assets/preview/dish/20260506/example.png");
    }
}
