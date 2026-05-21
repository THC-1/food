package com.eatnow.backend.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eatnow.backend.order.entity.MealOrder;
import com.eatnow.backend.order.vo.DishOrderSnapshotVo;
import com.eatnow.backend.order.vo.OrderVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper extends BaseMapper<MealOrder> {

    DishOrderSnapshotVo selectDishOrderSnapshot(@Param("dishId") Long dishId);

    long countByUserId(@Param("userId") Long userId);

    List<OrderVo> selectByUserId(
            @Param("userId") Long userId,
            @Param("offset") long offset,
            @Param("size") int size
    );

    OrderVo selectOwnedDetail(@Param("id") Long id, @Param("userId") Long userId);
}
