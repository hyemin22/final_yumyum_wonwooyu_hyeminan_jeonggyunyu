package com.yumyum.backend.meal.analyzer;

import lombok.Getter;

@Getter
public class EstimatedFoodItem {
    private final String name;
    private final float grams;
    private final int kcal;
    private final float carbG;
    private final float proteinG;
    private final float fatG;

    public EstimatedFoodItem(String name, float grams, int kcal, float carbG, float proteinG, float fatG) {
        this.name = name;
        this.grams = grams;
        this.kcal = kcal;
        this.carbG = carbG;
        this.proteinG = proteinG;
        this.fatG = fatG;
    }
}
