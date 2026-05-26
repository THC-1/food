package com.eatnow.backend.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("meal_order")
public class MealOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;
    private Long userId;
    private Long merchantId;
    private Long dishId;
    private Long sourceLotteryRecordId;
    private Long userCouponId;
    private String dishName;
    private String merchantName;
    private String canteenName;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private String remark;
    private String orderStatus;
    private String payStatus;
    private String payMethod;
    private String transactionNo;
    private String takeNo;
    private LocalDateTime paidAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
