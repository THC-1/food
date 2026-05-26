package com.eatnow.backend.coupon.service;

import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.lottery.entity.LotteryRecord;
import com.eatnow.backend.lottery.mapper.LotteryRecordMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CouponServiceAccessTest {

    private final UserCouponMapper userCouponMapper = mock(UserCouponMapper.class);
    private final LotteryRecordMapper lotteryRecordMapper = mock(LotteryRecordMapper.class);
    private final CouponService couponService = new CouponService(userCouponMapper, lotteryRecordMapper);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void merchantCanClaimCouponFromOwnDishLotteryRecord() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(8L, "merchant", List.of("MERCHANT")),
                        null,
                        List.of()
                )
        );
        LotteryRecord record = new LotteryRecord();
        record.setId(99L);
        record.setUserId(8L);
        record.setSourceType("DISH");
        record.setSourceId(12L);
        when(lotteryRecordMapper.selectOne(any())).thenReturn(record);
        when(userCouponMapper.selectOne(any())).thenReturn(null);
        when(userCouponMapper.insert(any(UserCoupon.class))).thenAnswer(invocation -> {
            UserCoupon coupon = invocation.getArgument(0);
            coupon.setId(66L);
            return 1;
        });

        assertThatCode(() -> couponService.claimLotteryCoupon(99L))
                .doesNotThrowAnyException();
    }

    @Test
    void unauthenticatedUserStillCannotClaimCoupon() {
        assertThatCode(() -> couponService.claimLotteryCoupon(99L))
                .isInstanceOf(BusinessException.class);
    }
}
