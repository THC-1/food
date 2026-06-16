package com.eatnow.backend.vector;

import com.eatnow.backend.dish.mapper.DishMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MyBatisDishVectorDocumentRepository implements DishVectorDocumentRepository {

    private final DishMapper dishMapper;
    private final DishVectorDocumentAssembler assembler;

    @Override
    public List<DishVectorDocument> findIndexableDishes() {
        return assembler.assemble(dishMapper.selectDishVectorSourceRows());
    }

    @Override
    public List<DishVectorDocument> findIndexableDishById(Long dishId) {
        if (dishId == null) {
            return List.of();
        }
        return assembler.assemble(dishMapper.selectDishVectorSourceRowsByDishId(dishId));
    }

    @Override
    public List<Long> findNonIndexableDishIds() {
        return dishMapper.selectNonIndexableDishIds();
    }

    @Override
    public int countIndexableDishes() {
        return findIndexableDishes().size();
    }
}
