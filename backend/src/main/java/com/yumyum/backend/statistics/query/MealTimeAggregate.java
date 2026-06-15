package com.yumyum.backend.statistics.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MealTimeAggregate {

    private String slot;
    private Integer averageMinute;
    private int mealCount;
}
