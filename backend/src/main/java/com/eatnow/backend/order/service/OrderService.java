package com.eatnow.backend.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.common.result.PageResult;
import com.eatnow.backend.common.utils.SecurityUtils;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.merchant.service.MerchantSettlementService;
import com.eatnow.backend.order.dto.OrderCreateRequest;
import com.eatnow.backend.order.dto.OrderPreviewRequest;
import com.eatnow.backend.order.entity.MealOrder;
import com.eatnow.backend.order.mapper.OrderMapper;
import com.eatnow.backend.order.vo.DishOrderSnapshotVo;
import com.eatnow.backend.order.vo.OrderPricePreviewVo;
import com.eatnow.backend.order.vo.OrderVo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String COUPON_STATUS_UNUSED = "UNUSED";
    private static final String COUPON_STATUS_USED = "USED";
    private static final String ORDER_STATUS_WAITING_PAY = "WAITING_PAY";
    private static final String ORDER_STATUS_PREPARING = "PREPARING";
    private static final String ORDER_STATUS_COMPLETED = "COMPLETED";
    private static final String ORDER_STATUS_CANCELLED = "CANCELLED";
    private static final String PAY_STATUS_UNPAID = "UNPAID";
    private static final String PAY_STATUS_PAID = "PAID";

    private final OrderMapper orderMapper;
    private final UserCouponMapper userCouponMapper;
    private final OrderPriceCalculator priceCalculator;
    private final MerchantSettlementService merchantSettlementService;

    public OrderPricePreviewVo preview(OrderPreviewRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        DishOrderSnapshotVo dish = getOrderableDish(request.getDishId());
        UserCoupon coupon = request.getUserCouponId() == null ? null : getUsableCoupon(userId, request.getUserCouponId(), dish);
        OrderPriceCalculation calculation = priceCalculator.calculate(dish.getPrice(), request.getQuantity(), toDiscount(coupon));
        return buildPreview(dish, request.getQuantity(), coupon, calculation);
    }

    @Transactional
    public OrderVo create(OrderCreateRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        DishOrderSnapshotVo dish = getOrderableDish(request.getDishId());
        UserCoupon coupon = request.getUserCouponId() == null ? null : getUsableCoupon(userId, request.getUserCouponId(), dish);
        int quantity = request.getQuantity() == null || request.getQuantity() < 1 ? 1 : request.getQuantity();
        OrderPriceCalculation calculation = priceCalculator.calculate(dish.getPrice(), quantity, toDiscount(coupon));

        MealOrder order = new MealOrder();
        order.setOrderNo(buildOrderNo(userId));
        order.setUserId(userId);
        order.setMerchantId(dish.getMerchantId());
        order.setDishId(dish.getDishId());
        order.setSourceLotteryRecordId(request.getSourceLotteryRecordId());
        order.setUserCouponId(coupon == null ? null : coupon.getId());
        order.setDishName(dish.getDishName());
        order.setMerchantName(dish.getMerchantName());
        order.setCanteenName(dish.getCanteenName());
        order.setUnitPrice(dish.getPrice());
        order.setQuantity(quantity);
        order.setOriginalAmount(calculation.originalAmount());
        order.setDiscountAmount(calculation.discountAmount());
        order.setPayAmount(calculation.payAmount());
        order.setRemark(request.getRemark());
        order.setOrderStatus(ORDER_STATUS_WAITING_PAY);
        order.setPayStatus(PAY_STATUS_UNPAID);
        orderMapper.insert(order);

        if (coupon != null) {
            userCouponMapper.update(
                    null,
                    new LambdaUpdateWrapper<UserCoupon>()
                            .eq(UserCoupon::getId, coupon.getId())
                            .eq(UserCoupon::getStatus, COUPON_STATUS_UNUSED)
                            .set(UserCoupon::getStatus, COUPON_STATUS_USED)
                            .set(UserCoupon::getOrderId, order.getId())
                            .set(UserCoupon::getUsedAt, LocalDateTime.now())
            );
        }

        return getOwnedOrder(order.getId(), userId);
    }

    @Transactional
    public OrderVo mockPay(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        MealOrder order = orderMapper.selectOne(
                new LambdaQueryWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "order not found");
        }
        if (PAY_STATUS_PAID.equals(order.getPayStatus())) {
            return getOwnedOrder(id, userId);
        }
        if (!ORDER_STATUS_WAITING_PAY.equals(order.getOrderStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "only waiting-pay orders can be paid");
        }
        orderMapper.update(
                null,
                new LambdaUpdateWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .eq(MealOrder::getOrderStatus, ORDER_STATUS_WAITING_PAY)
                        .eq(MealOrder::getPayStatus, PAY_STATUS_UNPAID)
                        .set(MealOrder::getPayStatus, PAY_STATUS_PAID)
                        .set(MealOrder::getPayMethod, "MOCK")
                        .set(MealOrder::getOrderStatus, ORDER_STATUS_PREPARING)
                        .set(MealOrder::getTakeNo, buildTakeNo(id))
                        .set(MealOrder::getPaidAt, LocalDateTime.now())
        );
        return getOwnedOrder(id, userId);
    }

    @Transactional
    public OrderVo complete(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        MealOrder order = orderMapper.selectOne(
                new LambdaQueryWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "order not found");
        }
        if (ORDER_STATUS_COMPLETED.equals(order.getOrderStatus())) {
            return getOwnedOrder(id, userId);
        }
        if (!ORDER_STATUS_PREPARING.equals(order.getOrderStatus()) || !PAY_STATUS_PAID.equals(order.getPayStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "only preparing orders can be completed");
        }

        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .eq(MealOrder::getOrderStatus, ORDER_STATUS_PREPARING)
                        .eq(MealOrder::getPayStatus, PAY_STATUS_PAID)
                        .set(MealOrder::getOrderStatus, ORDER_STATUS_COMPLETED)
                        .set(MealOrder::getCompletedAt, LocalDateTime.now())
        );
        if (updated == 1) {
            merchantSettlementService.settleCompletedOrder(order);
        }
        return getOwnedOrder(id, userId);
    }

    @Transactional
    public OrderVo cancel(Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        MealOrder order = orderMapper.selectOne(
                new LambdaQueryWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "order not found");
        }
        if (ORDER_STATUS_CANCELLED.equals(order.getOrderStatus())) {
            return getOwnedOrder(id, userId);
        }
        if (!ORDER_STATUS_WAITING_PAY.equals(order.getOrderStatus()) || !PAY_STATUS_UNPAID.equals(order.getPayStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "only unpaid orders can be cancelled");
        }

        int cancelled = orderMapper.update(
                null,
                new LambdaUpdateWrapper<MealOrder>()
                        .eq(MealOrder::getId, id)
                        .eq(MealOrder::getUserId, userId)
                        .eq(MealOrder::getOrderStatus, ORDER_STATUS_WAITING_PAY)
                        .eq(MealOrder::getPayStatus, PAY_STATUS_UNPAID)
                        .set(MealOrder::getOrderStatus, ORDER_STATUS_CANCELLED)
        );
        if (cancelled != 1) {
            throw new BusinessException(HttpStatus.CONFLICT, "order cancel failed, please refresh and retry");
        }
        if (order.getUserCouponId() != null) {
            int released = userCouponMapper.update(
                    null,
                    new LambdaUpdateWrapper<UserCoupon>()
                            .eq(UserCoupon::getId, order.getUserCouponId())
                            .eq(UserCoupon::getUserId, userId)
                            .eq(UserCoupon::getStatus, COUPON_STATUS_USED)
                            .eq(UserCoupon::getOrderId, order.getId())
                            .set(UserCoupon::getStatus, COUPON_STATUS_UNUSED)
                            .set(UserCoupon::getOrderId, null)
                            .set(UserCoupon::getUsedAt, null)
            );
            if (released != 1) {
                throw new BusinessException(HttpStatus.CONFLICT, "coupon release failed, order cancel rolled back");
            }
        }
        return getOwnedOrder(id, userId);
    }

    public PageResult<OrderVo> listMine(Integer page, Integer size) {
        Long userId = SecurityUtils.getCurrentUserId();
        int currentPage = page == null ? 1 : page;
        int currentSize = size == null ? 10 : size;
        long total = orderMapper.countByUserId(userId);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0, currentPage, currentSize);
        }
        long offset = (long) (currentPage - 1) * currentSize;
        return PageResult.of(orderMapper.selectByUserId(userId, offset, currentSize), total, currentPage, currentSize);
    }

    public OrderVo detail(Long id) {
        return getOwnedOrder(id, SecurityUtils.getCurrentUserId());
    }

    private OrderVo getOwnedOrder(Long id, Long userId) {
        OrderVo order = orderMapper.selectOwnedDetail(id, userId);
        if (order == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "order not found");
        }
        return order;
    }

    private DishOrderSnapshotVo getOrderableDish(Long dishId) {
        DishOrderSnapshotVo dish = orderMapper.selectDishOrderSnapshot(dishId);
        if (dish == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "dish not found or unavailable");
        }
        return dish;
    }

    private UserCoupon getUsableCoupon(Long userId, Long couponId, DishOrderSnapshotVo dish) {
        UserCoupon coupon = userCouponMapper.selectOne(
                new LambdaQueryWrapper<UserCoupon>()
                        .eq(UserCoupon::getId, couponId)
                        .eq(UserCoupon::getUserId, userId)
                        .last("LIMIT 1")
        );
        if (coupon == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "coupon not found");
        }
        if (!COUPON_STATUS_UNUSED.equals(coupon.getStatus())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon is not usable");
        }
        if (coupon.getExpireAt() != null && coupon.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon has expired");
        }
        if (!matchesScope(coupon, dish)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "coupon does not match this dish");
        }
        return coupon;
    }

    private boolean matchesScope(UserCoupon coupon, DishOrderSnapshotVo dish) {
        String scopeType = coupon.getScopeType();
        if (!StringUtils.hasText(scopeType) || "ALL".equals(scopeType)) {
            return true;
        }
        if ("DISH".equals(scopeType)) {
            return coupon.getScopeDishId() != null && coupon.getScopeDishId().equals(dish.getDishId());
        }
        if ("MERCHANT".equals(scopeType)) {
            return coupon.getScopeMerchantId() != null && coupon.getScopeMerchantId().equals(dish.getMerchantId());
        }
        return false;
    }

    private CouponDiscount toDiscount(UserCoupon coupon) {
        if (coupon == null) {
            return null;
        }
        return new CouponDiscount(
                coupon.getDiscountType(),
                coupon.getThresholdAmount(),
                coupon.getDiscountAmount(),
                coupon.getDiscountRate()
        );
    }

    private OrderPricePreviewVo buildPreview(
            DishOrderSnapshotVo dish,
            Integer quantity,
            UserCoupon coupon,
            OrderPriceCalculation calculation
    ) {
        OrderPricePreviewVo vo = new OrderPricePreviewVo();
        vo.setDishId(dish.getDishId());
        vo.setMerchantId(dish.getMerchantId());
        vo.setDishName(dish.getDishName());
        vo.setMerchantName(dish.getMerchantName());
        vo.setCanteenName(dish.getCanteenName());
        vo.setUnitPrice(dish.getPrice());
        vo.setQuantity(quantity == null || quantity < 1 ? 1 : quantity);
        vo.setUserCouponId(coupon == null ? null : coupon.getId());
        vo.setCouponName(coupon == null ? null : coupon.getCouponName());
        vo.setOriginalAmount(calculation.originalAmount());
        vo.setDiscountAmount(calculation.discountAmount());
        vo.setPayAmount(calculation.payAmount());
        return vo;
    }

    private String buildOrderNo(Long userId) {
        return "EN" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS")) + userId;
    }

    private String buildTakeNo(Long orderId) {
        return "A" + String.format("%04d", orderId % 10000);
    }
}
