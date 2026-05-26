package com.eatnow.backend.coupon.service;

import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.coupon.entity.CouponExchangeItem;
import com.eatnow.backend.coupon.entity.CouponTemplate;
import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.CouponExchangeItemMapper;
import com.eatnow.backend.coupon.mapper.CouponTemplateMapper;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.coupon.vo.CouponExchangeResultVo;
import com.eatnow.backend.coupon.vo.UserCouponVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponExchangeServiceTest {

    private final CouponExchangeItemMapper exchangeItemMapper = mock(CouponExchangeItemMapper.class);
    private final CouponTemplateMapper templateMapper = mock(CouponTemplateMapper.class);
    private final UserCouponMapper userCouponMapper = mock(UserCouponMapper.class);
    private final CouponPointService pointService = mock(CouponPointService.class);
    private final CouponTemplateIssuer issuer = mock(CouponTemplateIssuer.class);
    private final UserCouponVoFactory userCouponVoFactory = mock(UserCouponVoFactory.class);
    private final CouponExchangeService exchangeService = new CouponExchangeService(
            exchangeItemMapper,
            templateMapper,
            userCouponMapper,
            pointService,
            issuer,
            userCouponVoFactory
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void redeemDeductsPointsAndIssuesTemplateCoupon() {
        loginStudent(8L);
        CouponExchangeItem item = exchangeItem(12L, 9L, 100);
        CouponTemplate template = template(9L);
        UserCoupon issued = new UserCoupon();
        issued.setId(66L);
        UserCouponVo couponVo = new UserCouponVo();
        couponVo.setId(66L);
        when(exchangeItemMapper.selectOne(any())).thenReturn(item);
        when(templateMapper.selectOne(any())).thenReturn(template);
        when(pointService.deduct(8L, 100, "COUPON_EXCHANGE", 12L, "Coupon point exchange"))
                .thenReturn(account(8L, 25));
        when(issuer.issue(any(), any(), any(), any())).thenReturn(issued);
        when(userCouponVoFactory.from(issued)).thenReturn(couponVo);
        when(exchangeItemMapper.update(any(), any())).thenReturn(1);

        CouponExchangeResultVo result = exchangeService.redeem(12L);

        assertThat(result.getPointBalance()).isEqualTo(25);
        assertThat(result.getCoupon().getId()).isEqualTo(66L);
        verify(userCouponMapper).insert(issued);
        verify(exchangeItemMapper).update(any(), any());
    }

    private CouponExchangeItem exchangeItem(Long id, Long templateId, int pointCost) {
        CouponExchangeItem item = new CouponExchangeItem();
        item.setId(id);
        item.setCouponTemplateId(templateId);
        item.setPointCost(pointCost);
        item.setRemainingStock(1);
        item.setStatus("ACTIVE");
        return item;
    }

    private CouponTemplate template(Long id) {
        CouponTemplate template = new CouponTemplate();
        template.setId(id);
        template.setTemplateName("Exchange coupon");
        template.setDiscountType("AMOUNT");
        template.setThresholdAmount(new BigDecimal("12.00"));
        template.setDiscountAmount(new BigDecimal("3.00"));
        template.setScopeType("ALL");
        template.setStatus("ACTIVE");
        template.setValidDays(7);
        return template;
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
