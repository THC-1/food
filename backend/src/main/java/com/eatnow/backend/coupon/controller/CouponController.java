package com.eatnow.backend.coupon.controller;

import com.eatnow.backend.common.result.ApiResponse;
import com.eatnow.backend.coupon.service.CouponService;
import com.eatnow.backend.coupon.vo.UserCouponVo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @PostMapping("/lottery-records/{recordId}/claim")
    public ApiResponse<UserCouponVo> claimLotteryCoupon(@PathVariable Long recordId) {
        return ApiResponse.success(couponService.claimLotteryCoupon(recordId));
    }

    @GetMapping
    public ApiResponse<List<UserCouponVo>> listMine(@RequestParam(required = false) String status) {
        return ApiResponse.success(couponService.listMine(status));
    }
}
