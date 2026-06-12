package com.yumyum.backend.meal.analyzer;

import lombok.Getter;

import java.util.List;

@Getter
public class MealAnalysisResult {
    private final int kcal;
    private final float carbG;
    private final float proteinG;
    private final float fatG;
    private final List<EstimatedFoodItem> items;

    public MealAnalysisResult(int kcal, float carbG, float proteinG, float fatG, List<EstimatedFoodItem> items) {
        this.kcal = kcal;
        this.carbG = carbG;
        this.proteinG = proteinG;
        this.fatG = fatG;
        this.items = items;
    }
}
