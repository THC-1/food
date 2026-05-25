package com.eatnow.backend.vector;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DishVectorTextBuilderTest {

    @Test
    void buildsStableTextFromDishSemanticFields() {
        DishVectorDocument document = new DishVectorDocument(
                12L,
                3L,
                "番茄牛腩面",
                "面食",
                "番茄汤底，牛腩软烂，适合午餐",
                List.of("热汤", "牛肉", "暖胃")
        );

        String text = new DishVectorTextBuilder().build(document);

        assertThat(text).isEqualTo("""
                菜品：番茄牛腩面
                分类：面食
                描述：番茄汤底，牛腩软烂，适合午餐
                标签：热汤、牛肉、暖胃
                """.stripTrailing());
    }

    @Test
    void omitsBlankOptionalFields() {
        DishVectorDocument document = new DishVectorDocument(
                12L,
                null,
                "  鸡蛋羹  ",
                " ",
                null,
                List.of("清淡", " ", "清淡")
        );

        String text = new DishVectorTextBuilder().build(document);

        assertThat(text).isEqualTo("""
                菜品：鸡蛋羹
                标签：清淡
                """.stripTrailing());
    }
}
