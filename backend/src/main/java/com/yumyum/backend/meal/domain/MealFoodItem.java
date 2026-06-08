package com.yumyum.backend.meal.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MealFoodItem {
    private Long id;
    private Long mealEntryId;
    private Long foodId;
    private String name;
    private Float grams;
    private Integer kcal;
    private Float carbG;
    private Float proteinG;
    private Float fatG;
    private Boolean isAiEstimated;
}
