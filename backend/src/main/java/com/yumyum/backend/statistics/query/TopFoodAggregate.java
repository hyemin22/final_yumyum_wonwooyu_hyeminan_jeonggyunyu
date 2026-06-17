package com.yumyum.backend.statistics.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class TopFoodAggregate {

    private Long foodId;
    private String name;
    private int mealCount;
}
