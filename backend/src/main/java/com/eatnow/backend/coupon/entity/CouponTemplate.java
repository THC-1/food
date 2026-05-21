package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("coupon_template")
public class CouponTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String templateName;
    private String discountType;
    private BigDecimal thresholdAmount;
    private BigDecimal discountAmount;
    private BigDecimal discountRate;
    private String scopeType;
    private Long scopeMerchantId;
    private Long scopeDishId;
    private Integer validDays;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
