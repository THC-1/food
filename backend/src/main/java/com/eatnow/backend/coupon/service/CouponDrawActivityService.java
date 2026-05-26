package com.eatnow.backend.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.coupon.entity.CouponDrawPool;
import com.eatnow.backend.coupon.entity.CouponDrawPoolItem;
import com.eatnow.backend.coupon.entity.CouponDrawRecord;
import com.eatnow.backend.coupon.entity.CouponTemplate;
import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.CouponDrawPoolItemMapper;
import com.eatnow.backend.coupon.mapper.CouponDrawPoolMapper;
import com.eatnow.backend.coupon.mapper.CouponDrawRecordMapper;
import com.eatnow.backend.coupon.mapper.CouponTemplateMapper;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.coupon.vo.CouponDrawResultVo;
import com.eatnow.backend.coupon.vo.CouponDrawHomeVo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CouponDrawActivityService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String RESULT_TYPE_COUPON = "COUPON";
    private static final String RESULT_TYPE_POINT_COMPENSATION = "POINT_COMPENSATION";

    private final CouponDrawRecordMapper drawRecordMapper;
    private final CouponDrawPoolMapper drawPoolMapper;
    private final CouponDrawPoolItemMapper drawPoolItemMapper;
    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper userCouponMapper;
    private final CouponPointService pointService;
    private final CouponExchangeService exchangeService;
    private final CouponDrawSelector selector;
    private final CouponTemplateIssuer issuer;
    private final UserCouponVoFactory userCouponVoFactory;

    public CouponDrawHomeVo home() {
        Long userId = SecurityUtils.getCurrentUserId();
        CouponDrawRecord record = findTodayRecord(userId, LocalDate.now());
        CouponDrawHomeVo home = new CouponDrawHomeVo();
        home.setCanDrawToday(record == null);
        home.setTodayResult(record == null ? null : toResult(record));
        home.setPointBalance(pointService.balanceOf(userId));
        home.setExchangePreview(exchangeService.preview(3));
        return home;
    }

    @Transactional
    public CouponDrawResultVo drawToday() {
        Long userId = SecurityUtils.getCurrentUserId();
        LocalDate drawDate = LocalDate.now();
        rejectExistingRecord(userId, drawDate);

        CouponDrawPool pool = getActivePool();
        CouponDrawPoolItem item = selector.select(
                loadItems(pool.getId()),
                bound -> ThreadLocalRandom.current().nextInt(bound)
        );
        if (RESULT_TYPE_POINT_COMPENSATION.equals(item.getResultType())) {
            return awardPoints(userId, pool, item, drawDate);
        }
        if (RESULT_TYPE_COUPON.equals(item.getResultType())) {
            return awardCoupon(userId, pool, item, drawDate);
        }
        throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon draw item is invalid");
    }

    private void rejectExistingRecord(Long userId, LocalDate drawDate) {
        CouponDrawRecord existing = findTodayRecord(userId, drawDate);
        if (existing != null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "already drew today");
        }
    }

    private CouponDrawRecord findTodayRecord(Long userId, LocalDate drawDate) {
        return drawRecordMapper.selectOne(
                new LambdaQueryWrapper<CouponDrawRecord>()
                        .eq(CouponDrawRecord::getUserId, userId)
                        .eq(CouponDrawRecord::getDrawDate, drawDate)
                        .last("LIMIT 1")
        );
    }

    private CouponDrawPool getActivePool() {
        CouponDrawPool pool = drawPoolMapper.selectOne(
                new LambdaQueryWrapper<CouponDrawPool>()
                        .eq(CouponDrawPool::getStatus, STATUS_ACTIVE)
                        .orderByDesc(CouponDrawPool::getId)
                        .last("LIMIT 1")
        );
        if (pool == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon draw pool is unavailable");
        }
        return pool;
    }

    private List<CouponDrawPoolItem> loadItems(Long poolId) {
        return drawPoolItemMapper.selectList(
                new LambdaQueryWrapper<CouponDrawPoolItem>()
                        .eq(CouponDrawPoolItem::getPoolId, poolId)
                        .eq(CouponDrawPoolItem::getStatus, STATUS_ACTIVE)
                        .orderByAsc(CouponDrawPoolItem::getSortOrder)
        );
    }

    private CouponDrawResultVo awardPoints(
            Long userId,
            CouponDrawPool pool,
            CouponDrawPoolItem item,
            LocalDate drawDate
    ) {
        CouponDrawRecord record = createRecord(userId, pool, item, drawDate);
        record.setPointAmount(item.getPointAmount());
        drawRecordMapper.insert(record);
        PointAccount account = pointService.grant(
                userId,
                item.getPointAmount(),
                "COUPON_DRAW_MISS",
                record.getId(),
                "Daily coupon draw miss"
        );
        return CouponDrawResultVo.pointCompensation(record.getId(), item.getPointAmount(), account.getBalance());
    }

    private CouponDrawResultVo awardCoupon(
            Long userId,
            CouponDrawPool pool,
            CouponDrawPoolItem item,
            LocalDate drawDate
    ) {
        CouponTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<CouponTemplate>()
                        .eq(CouponTemplate::getId, item.getCouponTemplateId())
                        .eq(CouponTemplate::getStatus, STATUS_ACTIVE)
                        .last("LIMIT 1")
        );
        if (template == null) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "coupon template is unavailable");
        }

        deductInventory(item);
        UserCoupon coupon = issuer.issue(userId, template, "COUPON_DRAW", LocalDateTime.now());
        userCouponMapper.insert(coupon);
        CouponDrawRecord record = createRecord(userId, pool, item, drawDate);
        record.setUserCouponId(coupon.getId());
        drawRecordMapper.insert(record);
        return CouponDrawResultVo.coupon(record.getId(), userCouponVoFactory.from(coupon));
    }

    private void deductInventory(CouponDrawPoolItem item) {
        if (item.getRemainingStock() == null) {
            return;
        }
        if (item.getRemainingStock() <= 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon prize is sold out");
        }
        int affected = drawPoolItemMapper.update(
                null,
                new LambdaUpdateWrapper<CouponDrawPoolItem>()
                        .eq(CouponDrawPoolItem::getId, item.getId())
                        .gt(CouponDrawPoolItem::getRemainingStock, 0)
                        .setSql("remaining_stock = remaining_stock - 1")
        );
        if (affected == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon prize is sold out");
        }
    }

    private CouponDrawRecord createRecord(
            Long userId,
            CouponDrawPool pool,
            CouponDrawPoolItem item,
            LocalDate drawDate
    ) {
        CouponDrawRecord record = new CouponDrawRecord();
        record.setUserId(userId);
        record.setPoolId(pool.getId());
        record.setPoolItemId(item.getId());
        record.setDrawDate(drawDate);
        record.setResultType(item.getResultType());
        record.setPointAmount(0);
        return record;
    }

    private CouponDrawResultVo toResult(CouponDrawRecord record) {
        if (RESULT_TYPE_POINT_COMPENSATION.equals(record.getResultType())) {
            return CouponDrawResultVo.pointCompensation(record.getId(), record.getPointAmount(), null);
        }
        if (RESULT_TYPE_COUPON.equals(record.getResultType()) && record.getUserCouponId() != null) {
            UserCoupon coupon = userCouponMapper.selectById(record.getUserCouponId());
            return CouponDrawResultVo.coupon(record.getId(), coupon == null ? null : userCouponVoFactory.from(coupon));
        }
        return null;
    }
}
