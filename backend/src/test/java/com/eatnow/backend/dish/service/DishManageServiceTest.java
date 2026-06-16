package com.eatnow.backend.dish.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.eatnow.backend.auth.security.AuthenticatedUser;
import com.eatnow.backend.campus.entity.Canteen;
import com.eatnow.backend.campus.entity.Stall;
import com.eatnow.backend.campus.mapper.CanteenMapper;
import com.eatnow.backend.campus.mapper.StallMapper;
import com.eatnow.backend.common.enums.RoleCode;
import com.eatnow.backend.dish.dto.DishSaveRequest;
import com.eatnow.backend.dish.entity.Dish;
import com.eatnow.backend.dish.mapper.CategoryMapper;
import com.eatnow.backend.dish.mapper.DishMapper;
import com.eatnow.backend.dish.mapper.TagMapper;
import com.eatnow.backend.merchant.entity.Merchant;
import com.eatnow.backend.merchant.mapper.MerchantMapper;
import com.eatnow.backend.vector.DishVectorSyncService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DishManageServiceTest {

    private final DishMapper dishMapper = mock(DishMapper.class);
    private final MerchantMapper merchantMapper = mock(MerchantMapper.class);
    private final StallMapper stallMapper = mock(StallMapper.class);
    private final CanteenMapper canteenMapper = mock(CanteenMapper.class);
    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final TagMapper tagMapper = mock(TagMapper.class);
    private final DishVectorSyncService vectorSyncService = mock(DishVectorSyncService.class);
    private final DishManageService service = new DishManageService(
            dishMapper,
            merchantMapper,
            stallMapper,
            canteenMapper,
            categoryMapper,
            tagMapper,
            vectorSyncService
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createDishSyncsNewDishVectorAfterPersistingDish() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(
                new AuthenticatedUser(7L, "merchant", List.of(RoleCode.MERCHANT.name())),
                null
        ));
        Merchant merchant = new Merchant();
        merchant.setId(11L);
        merchant.setUserId(7L);
        merchant.setStallId(21L);
        merchant.setApplyStatus("APPROVED");
        merchant.setStatus("OPEN");
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant);
        Stall stall = new Stall();
        stall.setId(21L);
        stall.setCanteenId(31L);
        stall.setStatus("OPEN");
        when(stallMapper.selectById(21L)).thenReturn(stall);
        Canteen canteen = new Canteen();
        canteen.setId(31L);
        canteen.setStatus("OPEN");
        when(canteenMapper.selectById(31L)).thenReturn(canteen);
        when(dishMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        doAnswer(invocation -> {
            Dish dish = invocation.getArgument(0);
            dish.setId(101L);
            return 1;
        }).when(dishMapper).insert(any(Dish.class));

        Long dishId = service.createDish(request());

        verify(vectorSyncService).syncDishVector(101L);
    }

    private DishSaveRequest request() {
        DishSaveRequest request = new DishSaveRequest();
        request.setName("番茄炒蛋");
        request.setDescription("经典家常菜");
        request.setPrice(new BigDecimal("12.50"));
        request.setImages(List.of());
        request.setTagIds(List.of());
        return request;
    }
}
