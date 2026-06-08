package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.meal.domain.Food;
import lombok.Getter;

@Getter
public class FoodResponse {

    private final Long id;

    @JsonProperty("food_code")
    private final String foodCode;

    private final String name;
    private final String maker;
    private final String category;

    @JsonProperty("base_amount_g")
    private final Float baseAmountG;

    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    public FoodResponse(Food food) {
        this.id = food.getId();
        this.foodCode = food.getFoodCode();
        this.name = food.getName();
        this.maker = food.getMaker();
        this.category = food.getCategory();
        this.baseAmountG = food.getBaseAmountG();
        this.kcal = food.getKcal();
        this.carbG = food.getCarbG();
        this.proteinG = food.getProteinG();
        this.fatG = food.getFatG();
    }
}
