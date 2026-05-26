package com.eatnow.backend.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eatnow.backend.merchant.entity.MerchantSettlementAccount;
import com.eatnow.backend.merchant.entity.MerchantSettlementLedger;
import com.eatnow.backend.merchant.mapper.MerchantSettlementAccountMapper;
import com.eatnow.backend.merchant.mapper.MerchantSettlementLedgerMapper;
import com.eatnow.backend.merchant.vo.SettlementAccountVo;
import com.eatnow.backend.merchant.vo.SettlementLedgerVo;
import com.eatnow.backend.order.entity.MealOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MerchantSettlementService {

    private static final String SETTLEMENT_TYPE_ORDER_COMPLETED = "ORDER_COMPLETED";

    private final MerchantSettlementAccountMapper accountMapper;
    private final MerchantSettlementLedgerMapper ledgerMapper;

    @Transactional
    public void settleCompletedOrder(MealOrder order) {
        if (order == null || order.getId() == null || order.getMerchantId() == null || order.getPayAmount() == null) {
            return;
        }
        if (ledgerMapper.exists(new LambdaQueryWrapper<MerchantSettlementLedger>()
                .eq(MerchantSettlementLedger::getOrderId, order.getId()))) {
            return;
        }

        ensureAccount(order.getMerchantId());
        BigDecimal amount = order.getPayAmount();
        accountMapper.update(
                null,
                new LambdaUpdateWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, order.getMerchantId())
                        .setSql("available_balance = available_balance + " + amount.toPlainString())
                        .setSql("total_settled_amount = total_settled_amount + " + amount.toPlainString())
        );

        MerchantSettlementAccount account = accountMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, order.getMerchantId())
                        .last("LIMIT 1")
        );
        MerchantSettlementLedger ledger = new MerchantSettlementLedger();
        ledger.setMerchantId(order.getMerchantId());
        ledger.setOrderId(order.getId());
        ledger.setSettlementType(SETTLEMENT_TYPE_ORDER_COMPLETED);
        ledger.setAmount(amount);
        ledger.setBalanceAfter(account.getAvailableBalance());
        ledger.setSettledAt(LocalDateTime.now());
        ledgerMapper.insert(ledger);
    }

    public SettlementAccountVo getAccount(Long merchantId) {
        MerchantSettlementAccount account = accountMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, merchantId)
                        .last("LIMIT 1")
        );
        if (account == null) {
            SettlementAccountVo vo = new SettlementAccountVo();
            vo.setAvailableBalance(BigDecimal.ZERO);
            vo.setTotalSettledAmount(BigDecimal.ZERO);
            return vo;
        }
        SettlementAccountVo vo = new SettlementAccountVo();
        vo.setAvailableBalance(account.getAvailableBalance());
        vo.setTotalSettledAmount(account.getTotalSettledAmount());
        return vo;
    }

    public List<SettlementLedgerVo> getLedger(Long merchantId, int page, int size) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1) {
            size = 1;
        } else if (size > 50) {
            size = 50;
        }
        long offset = (long) (page - 1) * size;
        return ledgerMapper.selectLedgerPage(merchantId, offset, size);
    }

    private void ensureAccount(Long merchantId) {
        MerchantSettlementAccount account = accountMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, merchantId)
                        .last("LIMIT 1")
        );
        if (account != null) {
            return;
        }
        MerchantSettlementAccount newAccount = new MerchantSettlementAccount();
        newAccount.setMerchantId(merchantId);
        newAccount.setAvailableBalance(BigDecimal.ZERO);
        newAccount.setTotalSettledAmount(BigDecimal.ZERO);
        accountMapper.insert(newAccount);
    }
}
