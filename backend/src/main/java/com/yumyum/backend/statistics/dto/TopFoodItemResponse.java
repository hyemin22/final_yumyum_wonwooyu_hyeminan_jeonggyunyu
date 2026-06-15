package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.statistics.query.TopFoodAggregate;
import lombok.Getter;

@Getter
public class TopFoodItemResponse {

    private final int rank;

    @JsonProperty("food_id")
    private final Long foodId;

    private final String name;

    @JsonProperty("meal_count")
    private final int mealCount;

    // 음식 집계 결과에 화면 표시 순위를 부여한다.
    public TopFoodItemResponse(
            int rank,
            TopFoodAggregate aggregate) {
        this.rank = rank;
        this.foodId = aggregate.getFoodId();
        this.name = aggregate.getName();
        this.mealCount = aggregate.getMealCount();
    }
}
