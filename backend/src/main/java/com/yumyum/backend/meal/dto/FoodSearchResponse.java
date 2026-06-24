package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class FoodSearchResponse {

    private final List<FoodResponse> items;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    public FoodSearchResponse(List<FoodResponse> items, String nextCursor) {
        this.items = items;
        this.nextCursor = nextCursor;
    }
}
