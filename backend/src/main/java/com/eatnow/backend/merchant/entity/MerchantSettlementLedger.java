package com.eatnow.backend.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("merchant_settlement_ledger")
public class MerchantSettlementLedger {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;
    private Long orderId;
    private String transactionNo;
    private String settlementType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private LocalDateTime settledAt;
    private LocalDateTime createdAt;
}
