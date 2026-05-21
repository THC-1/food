package com.eatnow.backend.coupon.controller;

import com.eatnow.backend.coupon.service.CouponDrawActivityService;
import com.eatnow.backend.coupon.service.CouponExchangeService;
import com.eatnow.backend.coupon.vo.CouponDrawHomeVo;
import com.eatnow.backend.coupon.vo.CouponDrawResultVo;
import com.eatnow.backend.coupon.vo.CouponExchangeCatalogVo;
import com.eatnow.backend.coupon.vo.CouponExchangeResultVo;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponActivityControllerTest {

    private final CouponDrawActivityService drawService = mock(CouponDrawActivityService.class);
    private final CouponExchangeService exchangeService = mock(CouponExchangeService.class);
    private final CouponDrawController drawController = new CouponDrawController(drawService);
    private final CouponExchangeController exchangeController = new CouponExchangeController(exchangeService);

    @Test
    void drawControllerDelegatesHomeAndDrawCommands() {
        CouponDrawHomeVo home = new CouponDrawHomeVo();
        CouponDrawResultVo drawResult = CouponDrawResultVo.pointCompensation(8L, 20, 20);
        when(drawService.home()).thenReturn(home);
        when(drawService.drawToday()).thenReturn(drawResult);

        assertThat(drawController.home().getData()).isSameAs(home);
        assertThat(drawController.draw().getData()).isSameAs(drawResult);
        verify(drawService).home();
        verify(drawService).drawToday();
    }

    @Test
    void exchangeControllerDelegatesCatalogAndRedemption() {
        CouponExchangeCatalogVo catalog = new CouponExchangeCatalogVo();
        CouponExchangeResultVo result = new CouponExchangeResultVo();
        when(exchangeService.catalog()).thenReturn(catalog);
        when(exchangeService.redeem(12L)).thenReturn(result);

        assertThat(exchangeController.items().getData()).isSameAs(catalog);
        assertThat(exchangeController.redeem(12L).getData()).isSameAs(result);
        verify(exchangeService).catalog();
        verify(exchangeService).redeem(12L);
    }
}
