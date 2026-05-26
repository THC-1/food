package com.eatnow.backend.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("merchant_settlement_account")
public class MerchantSettlementAccount {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long merchantId;
    private BigDecimal availableBalance;
    private BigDecimal totalSettledAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
