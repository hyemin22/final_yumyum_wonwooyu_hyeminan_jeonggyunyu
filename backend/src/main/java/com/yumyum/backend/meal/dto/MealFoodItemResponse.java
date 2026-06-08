package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.meal.domain.MealFoodItem;
import lombok.Getter;

@Getter
public class MealFoodItemResponse {

    private final Long id;

    @JsonProperty("food_id")
    private final Long foodId;

    private final String name;
    private final Float grams;
    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    @JsonProperty("is_ai_estimated")
    private final Boolean isAiEstimated;

    public MealFoodItemResponse(MealFoodItem item) {
        this.id = item.getId();
        this.foodId = item.getFoodId();
        this.name = item.getName();
        this.grams = item.getGrams();
        this.kcal = item.getKcal();
        this.carbG = item.getCarbG();
        this.proteinG = item.getProteinG();
        this.fatG = item.getFatG();
        this.isAiEstimated = item.getIsAiEstimated();
    }
}
