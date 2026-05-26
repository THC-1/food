package com.eatnow.backend.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("point_ledger")
public class PointLedger {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;
    private Integer changeAmount;
    private Integer balanceAfter;
    private String sourceType;
    private Long sourceId;
    private String remark;
    private LocalDateTime createdAt;
}
