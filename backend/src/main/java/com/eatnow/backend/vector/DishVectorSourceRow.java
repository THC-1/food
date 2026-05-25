package com.eatnow.backend.vector;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DishVectorSourceRow {

    private Long dishId;
    private Long categoryId;
    private String dishName;
    private String categoryName;
    private String description;
    private String tagName;
}
