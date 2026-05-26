package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("coupon_draw_pool")
public class CouponDrawPool {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String poolName;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
