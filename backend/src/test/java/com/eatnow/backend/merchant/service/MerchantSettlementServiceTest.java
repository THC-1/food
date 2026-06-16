package com.eatnow.backend.merchant.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.eatnow.backend.merchant.entity.MerchantSettlementAccount;
import com.eatnow.backend.merchant.entity.MerchantSettlementLedger;
import com.eatnow.backend.merchant.mapper.MerchantMapper;
import com.eatnow.backend.merchant.mapper.MerchantSettlementAccountMapper;
import com.eatnow.backend.merchant.mapper.MerchantSettlementLedgerMapper;
import com.eatnow.backend.order.entity.MealOrder;
import com.eatnow.backend.order.mapper.OrderMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MerchantSettlementServiceTest {

    private final MerchantSettlementAccountMapper accountMapper = mock(MerchantSettlementAccountMapper.class);
    private final MerchantSettlementLedgerMapper ledgerMapper = mock(MerchantSettlementLedgerMapper.class);
    private final MerchantMapper merchantMapper = mock(MerchantMapper.class);
    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final MerchantSettlementService merchantSettlementService =
            new MerchantSettlementService(accountMapper, ledgerMapper, merchantMapper, orderMapper);

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, MerchantSettlementAccount.class);
        TableInfoHelper.initTableInfo(assistant, MerchantSettlementLedger.class);
    }

    @Test
    void settleCompletedOrderCreatesAccountCreditsBalanceAndWritesLedger() {
        MealOrder order = completedOrder(12L, 3L, "18.50");
        when(ledgerMapper.exists(any())).thenReturn(false);
        when(accountMapper.selectOne(any()))
                .thenReturn(null)
                .thenReturn(account(7L, 3L, "18.50", "18.50"));
        when(accountMapper.insert(any(MerchantSettlementAccount.class))).thenAnswer(invocation -> {
            MerchantSettlementAccount account = invocation.getArgument(0);
            account.setId(7L);
            return 1;
        });
        when(accountMapper.update(isNull(), any())).thenReturn(1);

        merchantSettlementService.settleCompletedOrder(order);

        verify(accountMapper).insert(org.mockito.ArgumentMatchers.<MerchantSettlementAccount>argThat(account ->
                account.getMerchantId().equals(3L)
                        && account.getAvailableBalance().compareTo(BigDecimal.ZERO) == 0
                        && account.getTotalSettledAmount().compareTo(BigDecimal.ZERO) == 0
        ));
        verify(accountMapper).update(isNull(), any());
        verify(ledgerMapper).insert(org.mockito.ArgumentMatchers.<MerchantSettlementLedger>argThat(ledger ->
                ledger.getMerchantId().equals(3L)
                        && ledger.getOrderId().equals(12L)
                        && ledger.getAmount().compareTo(new BigDecimal("18.50")) == 0
                        && ledger.getBalanceAfter().compareTo(new BigDecimal("18.50")) == 0
                        && "ORDER_COMPLETED".equals(ledger.getSettlementType())
                        && ledger.getSettledAt() != null
        ));
    }

    @Test
    void settleCompletedOrderSkipsWhenLedgerAlreadyExists() {
        MealOrder order = completedOrder(12L, 3L, "18.50");
        when(ledgerMapper.exists(any())).thenReturn(true);

        merchantSettlementService.settleCompletedOrder(order);

        verify(accountMapper, never()).insert(any(MerchantSettlementAccount.class));
        verify(accountMapper, never()).update(any(), any());
        verify(ledgerMapper, never()).insert(any(MerchantSettlementLedger.class));
    }

    @Test
    void settleCompletedOrderRejectsMissingMerchantOrAmount() {
        MealOrder order = completedOrder(12L, null, "18.50");

        merchantSettlementService.settleCompletedOrder(order);

        verify(ledgerMapper, never()).exists(any());
        verify(accountMapper, never()).insert(any(MerchantSettlementAccount.class));
    }

    private MealOrder completedOrder(Long orderId, Long merchantId, String payAmount) {
        MealOrder order = new MealOrder();
        order.setId(orderId);
        order.setMerchantId(merchantId);
        order.setPayAmount(new BigDecimal(payAmount));
        return order;
    }

    private MerchantSettlementAccount account(Long id, Long merchantId, String availableBalance, String totalSettledAmount) {
        MerchantSettlementAccount account = new MerchantSettlementAccount();
        account.setId(id);
        account.setMerchantId(merchantId);
        account.setAvailableBalance(new BigDecimal(availableBalance));
        account.setTotalSettledAmount(new BigDecimal(totalSettledAmount));
        return account;
    }
}
