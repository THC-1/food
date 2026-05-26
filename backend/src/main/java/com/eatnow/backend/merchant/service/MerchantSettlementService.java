package com.eatnow.backend.merchant.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eatnow.backend.common.enums.RoleCode;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.merchant.entity.Merchant;
import com.eatnow.backend.merchant.entity.MerchantSettlementAccount;
import com.eatnow.backend.merchant.entity.MerchantSettlementLedger;
import com.eatnow.backend.merchant.mapper.MerchantMapper;
import com.eatnow.backend.merchant.mapper.MerchantSettlementAccountMapper;
import com.eatnow.backend.merchant.mapper.MerchantSettlementLedgerMapper;
import com.eatnow.backend.merchant.vo.SettlementAccountVo;
import com.eatnow.backend.merchant.vo.SettlementLedgerVo;
import com.eatnow.backend.order.entity.MealOrder;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MerchantSettlementService {

    private static final String APPLY_APPROVED = "APPROVED";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String SETTLEMENT_TYPE_ORDER_COMPLETED = "ORDER_COMPLETED";

    private final MerchantSettlementAccountMapper accountMapper;
    private final MerchantSettlementLedgerMapper ledgerMapper;
    private final MerchantMapper merchantMapper;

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

    public SettlementAccountVo getAccount() {
        Long merchantId = getCurrentMerchantId();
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

    public List<SettlementLedgerVo> getLedger(int page, int size) {
        Long merchantId = getCurrentMerchantId();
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

    @Transactional
    public void processWechatNotification(Long merchantId, BigDecimal amount,
                                           String transactionNo, LocalDateTime transactedAt) {
        MerchantSettlementLedger existing = ledgerMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementLedger>()
                        .eq(MerchantSettlementLedger::getTransactionNo, transactionNo));
        if (existing != null) {
            throw new BusinessException(HttpStatus.CONFLICT, "Transaction already processed");
        }

        ensureAccount(merchantId);

        String amountStr = amount.toPlainString();
        accountMapper.update(
                null,
                new LambdaUpdateWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, merchantId)
                        .setSql("available_balance = available_balance + " + amountStr)
                        .setSql("total_settled_amount = total_settled_amount + " + amountStr)
        );

        MerchantSettlementAccount account = accountMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementAccount>()
                        .eq(MerchantSettlementAccount::getMerchantId, merchantId)
                        .last("LIMIT 1")
        );

        MerchantSettlementLedger ledger = new MerchantSettlementLedger();
        ledger.setMerchantId(merchantId);
        ledger.setOrderId(0L);
        ledger.setTransactionNo(transactionNo);
        ledger.setSettlementType("WECHAT_NOTIFY");
        ledger.setAmount(amount);
        ledger.setBalanceAfter(account.getAvailableBalance());
        ledger.setSettledAt(transactedAt);
        ledger.setCreatedAt(LocalDateTime.now());
        ledgerMapper.insert(ledger);
    }

    private Long getCurrentMerchantId() {
        SecurityUtils.requireRole(RoleCode.MERCHANT);
        Merchant merchant = merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getUserId, SecurityUtils.getCurrentUserId())
                        .last("LIMIT 1")
        );
        if (merchant == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "Merchant not found");
        }
        if (!APPLY_APPROVED.equals(merchant.getApplyStatus()) || STATUS_DISABLED.equals(merchant.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Merchant is not approved or is disabled");
        }
        return merchant.getId();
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
