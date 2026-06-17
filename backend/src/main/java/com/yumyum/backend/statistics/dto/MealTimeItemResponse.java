package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalTime;

@Getter
public class MealTimeItemResponse {

    private final String slot;

    @JsonProperty("average_time")
    @JsonFormat(pattern = "HH:mm")
    private final LocalTime averageTime;

    @JsonProperty("meal_count")
    private final int mealCount;

    // 식사 유형별 평균 시각과 기록 수를 응답으로 구성한다.
    public MealTimeItemResponse(
            String slot,
            LocalTime averageTime,
            int mealCount) {
        this.slot = slot;
        this.averageTime = averageTime;
        this.mealCount = mealCount;
    }
}
