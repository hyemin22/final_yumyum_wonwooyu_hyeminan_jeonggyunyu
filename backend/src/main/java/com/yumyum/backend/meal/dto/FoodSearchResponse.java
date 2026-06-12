package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class FoodSearchResponse {

    private final List<FoodResponse> foods;

    @JsonProperty("next_cursor")
    private final Long nextCursor;

    public FoodSearchResponse(List<FoodResponse> foods, Long nextCursor) {
        this.foods = foods;
        this.nextCursor = nextCursor;
    }
}
