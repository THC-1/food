package com.eatnow.backend.coupon.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.coupon.entity.PointAccount;
import com.eatnow.backend.coupon.entity.PointLedger;
import com.eatnow.backend.coupon.mapper.PointAccountMapper;
import com.eatnow.backend.coupon.mapper.PointLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CouponPointService {

    private final PointAccountMapper pointAccountMapper;
    private final PointLedgerMapper pointLedgerMapper;

    public PointAccount grant(Long userId, int amount, String sourceType, Long sourceId, String remark) {
        PointAccount account = getOrCreate(userId);
        account.setBalance(account.getBalance() + amount);
        pointAccountMapper.updateById(account);
        writeLedger(userId, amount, account.getBalance(), sourceType, sourceId, remark);
        return account;
    }

    public PointAccount deduct(Long userId, int amount, String sourceType, Long sourceId, String remark) {
        PointAccount account = getOrCreate(userId);
        if (account.getBalance() < amount) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "points are insufficient");
        }
        account.setBalance(account.getBalance() - amount);
        pointAccountMapper.updateById(account);
        writeLedger(userId, -amount, account.getBalance(), sourceType, sourceId, remark);
        return account;
    }

    public Integer balanceOf(Long userId) {
        return getOrCreate(userId).getBalance();
    }

    private PointAccount getOrCreate(Long userId) {
        PointAccount account = pointAccountMapper.selectOne(
                new LambdaQueryWrapper<PointAccount>()
                        .eq(PointAccount::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (account != null) {
            if (account.getBalance() == null) {
                account.setBalance(0);
            }
            return account;
        }

        PointAccount created = new PointAccount();
        created.setUserId(userId);
        created.setBalance(0);
        pointAccountMapper.insert(created);
        return created;
    }

    private void writeLedger(
            Long userId,
            int changeAmount,
            int balanceAfter,
            String sourceType,
            Long sourceId,
            String remark
    ) {
        PointLedger ledger = new PointLedger();
        ledger.setUserId(userId);
        ledger.setChangeAmount(changeAmount);
        ledger.setBalanceAfter(balanceAfter);
        ledger.setSourceType(sourceType);
        ledger.setSourceId(sourceId);
        ledger.setRemark(remark);
        pointLedgerMapper.insert(ledger);
    }
}
