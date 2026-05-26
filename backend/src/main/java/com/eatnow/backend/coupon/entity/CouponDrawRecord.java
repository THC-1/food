package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("coupon_draw_record")
public class CouponDrawRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Long poolId;
    private Long poolItemId;
    private LocalDate drawDate;
    private String resultType;
    private Long userCouponId;
    private Integer pointAmount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
