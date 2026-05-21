package com.eatnow.backend.coupon.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.coupon.service.CouponExchangeService;
import com.eatnow.backend.coupon.vo.CouponExchangeCatalogVo;
import com.eatnow.backend.coupon.vo.CouponExchangeResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupon-exchange")
@RequiredArgsConstructor
public class CouponExchangeController {

    private final CouponExchangeService couponExchangeService;

    @GetMapping("/items")
    public ApiResponse<CouponExchangeCatalogVo> items() {
        return ApiResponse.success(couponExchangeService.catalog());
    }

    @PostMapping("/items/{id}/redeem")
    public ApiResponse<CouponExchangeResultVo> redeem(@PathVariable Long id) {
        return ApiResponse.success(couponExchangeService.redeem(id));
    }
}
