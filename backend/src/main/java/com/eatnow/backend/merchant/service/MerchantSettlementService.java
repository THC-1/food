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
import com.eatnow.backend.order.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantSettlementService {

    private static final String APPLY_APPROVED = "APPROVED";
    private static final String STATUS_DISABLED = "DISABLED";
    private static final String SETTLEMENT_TYPE_ORDER_COMPLETED = "ORDER_COMPLETED";
    private static final String ORDER_STATUS_WAITING_PAY = "WAITING_PAY";
    private static final String ORDER_STATUS_PREPARING = "PREPARING";
    private static final String PAY_STATUS_UNPAID = "UNPAID";
    private static final String PAY_STATUS_PAID = "PAID";
    private static final String PAY_METHOD_WECHAT = "WECHAT";
    private static final Pattern ORDER_NO_PATTERN = Pattern.compile("EN\\d{18,}");

    private final MerchantSettlementAccountMapper accountMapper;
    private final MerchantSettlementLedgerMapper ledgerMapper;
    private final MerchantMapper merchantMapper;
    private final OrderMapper orderMapper;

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
                                           String transactionNo, LocalDateTime transactedAt,
                                           String remark) {
        log.info("Wechat notify: merchantId={}, amount={}, txnNo={}, remark={}",
                merchantId, amount, transactionNo, remark);
        MerchantSettlementLedger existing = ledgerMapper.selectOne(
                new LambdaQueryWrapper<MerchantSettlementLedger>()
                        .eq(MerchantSettlementLedger::getTransactionNo, transactionNo));
        if (existing != null) {
            if (existing.getOrderId() != null && existing.getOrderId() > 0) {
                throw new BusinessException(HttpStatus.CONFLICT, "Transaction already processed");
            }
            // Previous entry was unmatched cash (orderId=0), revert balance and remove it
            accountMapper.update(null,
                    new LambdaUpdateWrapper<MerchantSettlementAccount>()
                            .eq(MerchantSettlementAccount::getMerchantId, merchantId)
                            .setSql("available_balance = available_balance - " + existing.getAmount().toPlainString())
                            .setSql("total_settled_amount = total_settled_amount - " + existing.getAmount().toPlainString())
            );
            ledgerMapper.deleteById(existing.getId());
        }

        MealOrder matchedOrder = matchOrderByRemark(remark);
        log.info("matchOrderByRemark result: {}", matchedOrder != null ? matchedOrder.getOrderNo() : "null");

        if (matchedOrder != null && (amount == null || amount.compareTo(matchedOrder.getPayAmount()) < 0)) {
            log.info("Amount check failed: paid={}, expected={}", amount, matchedOrder.getPayAmount());
            matchedOrder = null;
        }

        if (matchedOrder != null) {
            orderMapper.update(null,
                    new LambdaUpdateWrapper<MealOrder>()
                            .eq(MealOrder::getId, matchedOrder.getId())
                            .eq(MealOrder::getOrderStatus, ORDER_STATUS_WAITING_PAY)
                            .eq(MealOrder::getPayStatus, PAY_STATUS_UNPAID)
                            .set(MealOrder::getPayStatus, PAY_STATUS_PAID)
                            .set(MealOrder::getPayMethod, PAY_METHOD_WECHAT)
                            .set(MealOrder::getTransactionNo, transactionNo)
                            .set(MealOrder::getOrderStatus, ORDER_STATUS_PREPARING)
                            .set(MealOrder::getPaidAt, transactedAt)
            );

            MerchantSettlementLedger ledger = new MerchantSettlementLedger();
            ledger.setMerchantId(matchedOrder.getMerchantId());
            ledger.setOrderId(matchedOrder.getId());
            ledger.setTransactionNo(transactionNo);
            ledger.setSettlementType("WECHAT_NOTIFY");
            ledger.setAmount(matchedOrder.getPayAmount());
            ledger.setBalanceAfter(BigDecimal.ZERO);
            ledger.setSettledAt(transactedAt);
            ledger.setCreatedAt(LocalDateTime.now());
            ledgerMapper.insert(ledger);
            return;
        }

        BigDecimal effectiveAmount = amount != null ? amount : BigDecimal.ZERO;
        if (effectiveAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        ensureAccount(merchantId);

        String amountStr = effectiveAmount.toPlainString();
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
        ledger.setAmount(effectiveAmount);
        ledger.setBalanceAfter(account.getAvailableBalance());
        ledger.setSettledAt(transactedAt);
        ledger.setCreatedAt(LocalDateTime.now());
        ledgerMapper.insert(ledger);
    }

    private MealOrder matchOrderByRemark(String remark) {
        if (remark == null || remark.isBlank()) {
            return null;
        }
        java.util.regex.Matcher matcher = ORDER_NO_PATTERN.matcher(remark);
        while (matcher.find()) {
            String orderNo = matcher.group();
            // Match by globally-unique orderNo, no merchantId filter needed
            MealOrder order = orderMapper.selectOne(
                    new LambdaQueryWrapper<MealOrder>()
                            .eq(MealOrder::getOrderNo, orderNo)
                            .eq(MealOrder::getOrderStatus, ORDER_STATUS_WAITING_PAY)
                            .eq(MealOrder::getPayStatus, PAY_STATUS_UNPAID)
                            .last("LIMIT 1")
            );
            if (order != null) {
                return order;
            }
        }
        return null;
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
