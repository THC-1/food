package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("coupon_draw_pool_item")
public class CouponDrawPoolItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long poolId;
    private String resultType;
    private Long couponTemplateId;
    private Integer pointAmount;
    private Integer weight;
    private Integer remainingStock;
    private String status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
