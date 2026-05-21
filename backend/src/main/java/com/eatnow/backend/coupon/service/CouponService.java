package com.eatnow.backend.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.coupon.vo.UserCouponVo;
import com.eatnow.backend.lottery.entity.LotteryRecord;
import com.eatnow.backend.lottery.mapper.LotteryRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponService {

    private static final String STATUS_UNUSED = "UNUSED";
    private static final String SOURCE_TYPE_LOTTERY = "LOTTERY";
    private static final String LOTTERY_SOURCE_DISH = "DISH";

    private final UserCouponMapper userCouponMapper;
    private final LotteryRecordMapper lotteryRecordMapper;

    private final LotteryCouponGrantPolicy grantPolicy = new LotteryCouponGrantPolicy();

    @Transactional
    public UserCouponVo claimLotteryCoupon(Long lotteryRecordId) {
        Long userId = SecurityUtils.getCurrentUserId();
        LotteryRecord record = lotteryRecordMapper.selectOne(
                new LambdaQueryWrapper<LotteryRecord>()
                        .eq(LotteryRecord::getId, lotteryRecordId)
                        .eq(LotteryRecord::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (record == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "lottery record not found");
        }
        if (!LOTTERY_SOURCE_DISH.equals(record.getSourceType())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "only dish lottery results can claim coupons");
        }

        UserCoupon existing = userCouponMapper.selectOne(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getSourceType, SOURCE_TYPE_LOTTERY)
                        .eq(UserCoupon::getSourceLotteryRecordId, lotteryRecordId)
                        .last("LIMIT 1")
        );
        if (existing != null) {
            return toVo(existing);
        }

        LotteryCouponGrant grant = grantPolicy.defaultGrant(lotteryRecordId);
        LocalDateTime now = LocalDateTime.now();
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setCouponName(grant.name());
        coupon.setDiscountType(grant.discountType());
        coupon.setThresholdAmount(grant.thresholdAmount());
        coupon.setDiscountAmount(grant.discountAmount());
        coupon.setDiscountRate(grant.discountRate());
        coupon.setScopeType("DISH");
        coupon.setScopeDishId(record.getSourceId());
        coupon.setStatus(STATUS_UNUSED);
        coupon.setSourceType(SOURCE_TYPE_LOTTERY);
        coupon.setSourceLotteryRecordId(lotteryRecordId);
        coupon.setReceivedAt(now);
        coupon.setExpireAt(grant.expireAt());
        userCouponMapper.insert(coupon);
        return toVo(coupon);
    }

    public List<UserCouponVo> listMine(String status) {
        Long userId = SecurityUtils.getCurrentUserId();
        String normalizedStatus = status == null || status.isBlank() ? STATUS_UNUSED : status.trim().toUpperCase();
        return userCouponMapper.selectList(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(UserCoupon::getStatus, normalizedStatus)
                        .orderByAsc(UserCoupon::getExpireAt)
                        .orderByDesc(UserCoupon::getId)
        ).stream().map(this::toVo).toList();
    }

    private UserCouponVo toVo(UserCoupon coupon) {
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
