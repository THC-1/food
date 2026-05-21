package com.eatnow.backend.coupon.service;

import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.coupon.entity.CouponDrawPool;
import com.eatnow.backend.coupon.entity.CouponDrawPoolItem;
import com.eatnow.backend.coupon.entity.CouponDrawRecord;
import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.mapper.CouponDrawPoolItemMapper;
import com.eatnow.backend.coupon.mapper.CouponDrawPoolMapper;
import com.eatnow.backend.coupon.mapper.CouponDrawRecordMapper;
import com.eatnow.backend.coupon.mapper.CouponTemplateMapper;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.coupon.vo.CouponDrawResultVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponDrawActivityServiceTest {

    private final CouponDrawRecordMapper drawRecordMapper = mock(CouponDrawRecordMapper.class);
    private final CouponDrawPoolMapper drawPoolMapper = mock(CouponDrawPoolMapper.class);
    private final CouponDrawPoolItemMapper drawPoolItemMapper = mock(CouponDrawPoolItemMapper.class);
    private final CouponTemplateMapper templateMapper = mock(CouponTemplateMapper.class);
    private final UserCouponMapper userCouponMapper = mock(UserCouponMapper.class);
    private final CouponPointService pointService = mock(CouponPointService.class);
    private final CouponDrawSelector selector = mock(CouponDrawSelector.class);
    private final CouponTemplateIssuer issuer = mock(CouponTemplateIssuer.class);
    private final UserCouponVoFactory userCouponVoFactory = mock(UserCouponVoFactory.class);
    private final CouponDrawActivityService drawService = new CouponDrawActivityService(
            drawRecordMapper,
            drawPoolMapper,
            drawPoolItemMapper,
            templateMapper,
            userCouponMapper,
            pointService,
            selector,
            issuer,
            userCouponVoFactory
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsSecondDrawForSameUserAndDay() {
        loginStudent(8L);
        CouponDrawRecord existing = new CouponDrawRecord();
        existing.setId(41L);
        when(drawRecordMapper.selectOne(any())).thenReturn(existing);

        assertThatThrownBy(drawService::drawToday)
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already drew today");
    }

    @Test
    void missResultCreatesRecordAndAwardsConfiguredPoints() {
        loginStudent(8L);
        CouponDrawPool pool = activePool(5L);
        CouponDrawPoolItem item = pointItem(7L, 5L, 20);
        when(drawRecordMapper.selectOne(any())).thenReturn(null);
        when(drawPoolMapper.selectOne(any())).thenReturn(pool);
        when(drawPoolItemMapper.selectList(any())).thenReturn(List.of(item));
        when(selector.select(anyList(), any())).thenReturn(item);
        when(pointService.grant(8L, 20, "COUPON_DRAW_MISS", null, "Daily coupon draw miss"))
                .thenReturn(account(8L, 20));

        CouponDrawResultVo result = drawService.drawToday();

        assertThat(result.getResultType()).isEqualTo("POINT_COMPENSATION");
        assertThat(result.getPointAmount()).isEqualTo(20);
        verify(drawRecordMapper).insert(any(CouponDrawRecord.class));
    }

    private CouponDrawPool activePool(Long id) {
        CouponDrawPool pool = new CouponDrawPool();
        pool.setId(id);
        pool.setStatus("ACTIVE");
        return pool;
    }

    private CouponDrawPoolItem pointItem(Long id, Long poolId, int pointAmount) {
        CouponDrawPoolItem item = new CouponDrawPoolItem();
        item.setId(id);
        item.setPoolId(poolId);
        item.setStatus("ACTIVE");
        item.setResultType("POINT_COMPENSATION");
        item.setPointAmount(pointAmount);
        item.setWeight(1);
        return item;
    }

    private PointAccount account(Long userId, int balance) {
        PointAccount account = new PointAccount();
        account.setUserId(userId);
        account.setBalance(balance);
        return account;
    }

    private void loginStudent(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(userId, "student", List.of("STUDENT")),
                        null,
                        List.of()
                )
        );
    }
}
