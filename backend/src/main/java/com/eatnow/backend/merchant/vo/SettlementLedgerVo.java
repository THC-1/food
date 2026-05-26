package com.eatnow.backend.merchant.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class SettlementLedgerVo {

    private String orderNo;
    private String dishName;
    private BigDecimal payAmount;
    private BigDecimal settlementAmount;
    private BigDecimal balanceAfter;
    private LocalDateTime settledAt;
}
