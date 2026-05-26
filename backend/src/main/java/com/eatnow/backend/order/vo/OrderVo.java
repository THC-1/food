package com.eatnow.backend.order.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVo {

    private Long id;
    private String orderNo;
    private Long dishId;
    private String dishName;
    private String merchantName;
    private String canteenName;
    private String coverImageUrl;
    private BigDecimal unitPrice;
    private Integer quantity;
    private BigDecimal originalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private String remark;
    private String orderStatus;
    private String payStatus;
    private String payMethod;
    private String takeNo;
    private LocalDateTime paidAt;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
