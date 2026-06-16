package com.eatnow.backend.order.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.common.exception.BusinessException;
import com.eatnow.backend.coupon.entity.UserCoupon;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.merchant.service.MerchantSettlementService;
import com.eatnow.backend.order.entity.MealOrder;
import com.eatnow.backend.order.mapper.OrderMapper;
import com.eatnow.backend.order.vo.OrderVo;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderCompletionServiceTest {

    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final UserCouponMapper userCouponMapper = mock(UserCouponMapper.class);
    private final OrderPriceCalculator priceCalculator = mock(OrderPriceCalculator.class);
    private final MerchantSettlementService merchantSettlementService = mock(MerchantSettlementService.class);
    private final OrderService orderService = new OrderService(
            orderMapper,
            userCouponMapper,
            priceCalculator,
            merchantSettlementService
    );

    @BeforeAll
    static void initMealOrderTableInfo() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), MealOrder.class);
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), UserCoupon.class);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void completeReturnsCompletedOrderForOwnedPreparingOrder() {
        loginStudent(8L);
        MealOrder preparingOrder = order(12L, "PREPARING", "PAID");
        OrderVo completedOrder = new OrderVo();
        completedOrder.setId(12L);
        completedOrder.setOrderStatus("COMPLETED");
        completedOrder.setCompletedAt(LocalDateTime.now());
        when(orderMapper.selectOne(any())).thenReturn(preparingOrder);
        when(orderMapper.update(isNull(), any())).thenReturn(1);
        when(orderMapper.selectOwnedDetail(12L, 8L)).thenReturn(completedOrder);

        OrderVo result = orderService.complete(12L);

        assertThat(result).isSameAs(completedOrder);
        verify(orderMapper).update(isNull(), any());
    }

    @Test
    void completeSettlesPaidPreparingOrderForMerchant() {
        loginStudent(8L);
        MealOrder preparingOrder = order(12L, "PREPARING", "PAID");
        preparingOrder.setMerchantId(3L);
        preparingOrder.setPayAmount(new BigDecimal("18.50"));
        OrderVo completedOrder = new OrderVo();
        completedOrder.setId(12L);
        completedOrder.setOrderStatus("COMPLETED");
        completedOrder.setCompletedAt(LocalDateTime.now());
        when(orderMapper.selectOne(any())).thenReturn(preparingOrder);
        when(orderMapper.update(isNull(), any())).thenReturn(1);
        when(orderMapper.selectOwnedDetail(12L, 8L)).thenReturn(completedOrder);

        OrderVo result = orderService.complete(12L);

        assertThat(result).isSameAs(completedOrder);
        verify(merchantSettlementService).settleCompletedOrder(preparingOrder);
    }

    @Test
    void completeDoesNotSettleAlreadyCompletedOrderAgain() {
        loginStudent(8L);
        MealOrder completed = order(12L, "COMPLETED", "PAID");
        when(orderMapper.selectOne(any())).thenReturn(completed);
        OrderVo completedOrder = new OrderVo();
        completedOrder.setId(12L);
        completedOrder.setOrderStatus("COMPLETED");
        when(orderMapper.selectOwnedDetail(12L, 8L)).thenReturn(completedOrder);

        OrderVo result = orderService.complete(12L);

        assertThat(result).isSameAs(completedOrder);
        verify(merchantSettlementService, never()).settleCompletedOrder(any());
    }

    @Test
    void completeRejectsOrdersThatAreNotPreparing() {
        loginStudent(8L);
        when(orderMapper.selectOne(any())).thenReturn(order(12L, "WAITING_PAY", "UNPAID"));

        assertThatThrownBy(() -> orderService.complete(12L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("only preparing orders can be completed");

        verify(orderMapper, never()).update(any(), any());
        verify(merchantSettlementService, never()).settleCompletedOrder(any());
    }

    @Test
    void cancelRejectsWhenUsedCouponCannotBeReleasedInSameTransaction() {
        loginStudent(8L);
        MealOrder waitingPayOrder = order(12L, "WAITING_PAY", "UNPAID");
        waitingPayOrder.setUserCouponId(5L);
        when(orderMapper.selectOne(any())).thenReturn(waitingPayOrder);
        when(orderMapper.update(isNull(), any())).thenReturn(1);
        when(userCouponMapper.update(isNull(), any())).thenReturn(0);

        assertThatThrownBy(() -> orderService.cancel(12L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("coupon release failed");

        verify(userCouponMapper).update(isNull(), any());
    }

    private MealOrder order(Long id, String orderStatus, String payStatus) {
        MealOrder order = new MealOrder();
        order.setId(id);
        order.setUserId(8L);
        order.setOrderStatus(orderStatus);
        order.setPayStatus(payStatus);
        return order;
    }

    private void loginStudent(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(userId, "student", List.of("STUDENT")),
                        null,
                        List.of()
                )
        );
    }
}
