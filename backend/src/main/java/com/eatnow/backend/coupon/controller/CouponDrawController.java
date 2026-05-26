package com.eatnow.backend.coupon.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.coupon.service.CouponDrawActivityService;
import com.eatnow.backend.coupon.vo.CouponDrawHomeVo;
import com.eatnow.backend.coupon.vo.CouponDrawResultVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupon-draw")
@RequiredArgsConstructor
public class CouponDrawController {

    private final CouponDrawActivityService couponDrawActivityService;

    @GetMapping("/home")
    public ApiResponse<CouponDrawHomeVo> home() {
        return ApiResponse.success(couponDrawActivityService.home());
    }

    @PostMapping("/draw")
    public ApiResponse<CouponDrawResultVo> draw() {
        return ApiResponse.success(couponDrawActivityService.drawToday());
    }
}
