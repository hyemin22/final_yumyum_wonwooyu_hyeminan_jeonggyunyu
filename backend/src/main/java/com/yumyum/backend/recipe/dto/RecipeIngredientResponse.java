package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeIngredient;
import lombok.Getter;

@Getter
public class RecipeIngredientResponse {

    private final Long id;
    private final String name;
    private final Float amount;
    private final String unit;

    @JsonProperty("order_idx")
    private final Integer orderIdx;

    // AI가 분석한 레시피 재료와 실제 사용량을 응답으로 구성한다.
    public RecipeIngredientResponse(RecipeIngredient ingredient) {
        this.id = ingredient.getId();
        this.name = ingredient.getName();
        this.amount = ingredient.getAmount();
        this.unit = ingredient.getUnit();
        this.orderIdx = ingredient.getOrderIdx();
    }
}
