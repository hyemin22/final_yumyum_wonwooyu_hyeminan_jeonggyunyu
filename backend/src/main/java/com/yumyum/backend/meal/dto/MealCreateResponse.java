package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class MealCreateResponse {

    @JsonProperty("meal_id")
    private final Long mealId;

    private final String status;

    public MealCreateResponse(Long mealId, String status) {
        this.mealId = mealId;
        this.status = status;
    }
}
