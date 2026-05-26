package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("coupon_exchange_item")
public class CouponExchangeItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long couponTemplateId;
    private Integer pointCost;
    private Integer remainingStock;
    private String status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
