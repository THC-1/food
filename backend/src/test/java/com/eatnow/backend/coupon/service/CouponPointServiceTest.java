package com.eatnow.backend.coupon.service;

import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.entity.PointLedger;
import com.eatnow.backend.coupon.mapper.PointAccountMapper;
import com.eatnow.backend.coupon.mapper.PointLedgerMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponPointServiceTest {

    private final PointAccountMapper pointAccountMapper = mock(PointAccountMapper.class);
    private final PointLedgerMapper pointLedgerMapper = mock(PointLedgerMapper.class);
    private final CouponPointService pointService = new CouponPointService(pointAccountMapper, pointLedgerMapper);

    @Test
    void grantsMissCompensationIntoAccountAndLedger() {
        when(pointAccountMapper.selectOne(any())).thenReturn(null);
        when(pointAccountMapper.insert(any(PointAccount.class))).thenAnswer(invocation -> {
            PointAccount account = invocation.getArgument(0);
            account.setId(77L);
            return 1;
        });

        PointAccount account = pointService.grant(8L, 15, "COUPON_DRAW_MISS", 99L, "Daily draw miss");

        assertThat(account.getBalance()).isEqualTo(15);
        verify(pointLedgerMapper).insert(org.mockito.ArgumentMatchers.<PointLedger>argThat(ledger ->
                ledger.getChangeAmount() == 15
                        && ledger.getBalanceAfter() == 15
                        && "COUPON_DRAW_MISS".equals(ledger.getSourceType())));
    }

    @Test
    void deductsExchangeCostAndWritesNegativeLedger() {
        PointAccount account = new PointAccount();
        account.setId(11L);
        account.setUserId(8L);
        account.setBalance(120);
        when(pointAccountMapper.selectOne(any())).thenReturn(account);

        PointAccount updated = pointService.deduct(8L, 100, "COUPON_EXCHANGE", 12L, "Coupon point exchange");

        assertThat(updated.getBalance()).isEqualTo(20);
        verify(pointLedgerMapper).insert(org.mockito.ArgumentMatchers.<PointLedger>argThat(ledger ->
                ledger.getChangeAmount() == -100
                        && ledger.getBalanceAfter() == 20
                        && "COUPON_EXCHANGE".equals(ledger.getSourceType())));
    }
}
