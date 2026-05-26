package com.eatnow.backend.merchant.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class SettlementAccountVo {

    private BigDecimal availableBalance;
    private BigDecimal totalSettledAmount;
}
