package com.yumyum.backend.statistics.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class NutritionAggregate {

    private int mealCount;
    private int kcalTotal;
    private float carbG;
    private float proteinG;
    private float fatG;
}
