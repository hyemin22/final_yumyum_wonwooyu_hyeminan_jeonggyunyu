package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeStep;
import lombok.Getter;

@Getter
public class RecipeStepResponse {

    private final Long id;

    @JsonProperty("order_idx")
    private final Integer orderIdx;

    private final String text;

    // 레시피 조리 단계를 표시 순서와 함께 응답으로 구성한다.
    public RecipeStepResponse(RecipeStep step) {
        this.id = step.getId();
        this.orderIdx = step.getOrderIdx();
        this.text = step.getText();
    }
}
