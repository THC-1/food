package com.eatnow.backend.order.service;

import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.coupon.mapper.UserCouponMapper;
import com.eatnow.backend.merchant.service.MerchantSettlementService;
import com.eatnow.backend.order.dto.OrderPreviewRequest;
import com.eatnow.backend.order.mapper.OrderMapper;
import com.eatnow.backend.order.vo.DishOrderSnapshotVo;
import com.eatnow.backend.order.vo.OrderPricePreviewVo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrderPreviewServiceTest {

    private final OrderMapper orderMapper = mock(OrderMapper.class);
    private final UserCouponMapper userCouponMapper = mock(UserCouponMapper.class);
    private final MerchantSettlementService merchantSettlementService = mock(MerchantSettlementService.class);
    private final OrderService orderService = new OrderService(
            orderMapper,
            userCouponMapper,
            new OrderPriceCalculator(),
            merchantSettlementService
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void previewIncludesMerchantIdForClientCouponScopeMatching() {
        loginStudent(8L);
        DishOrderSnapshotVo dish = new DishOrderSnapshotVo();
        dish.setDishId(3L);
        dish.setMerchantId(22L);
        dish.setDishName("Test dish");
        dish.setMerchantName("Test merchant");
        dish.setCanteenName("Test canteen");
        dish.setPrice(new BigDecimal("16.00"));
        when(orderMapper.selectDishOrderSnapshot(3L)).thenReturn(dish);

        OrderPreviewRequest request = new OrderPreviewRequest();
        request.setDishId(3L);
        request.setQuantity(1);

        OrderPricePreviewVo result = orderService.preview(request);

        assertThat(result.getMerchantId()).isEqualTo(22L);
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
