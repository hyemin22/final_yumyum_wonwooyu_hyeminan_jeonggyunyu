package com.yumyum.backend.statistics.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class MealTimesResponse {

    private final int year;
    private final int month;
    private final List<MealTimeItemResponse> items;

    // 요청 연월과 식사 유형별 평균 시각을 응답으로 구성한다.
    public MealTimesResponse(
            int year,
            int month,
            List<MealTimeItemResponse> items) {
        this.year = year;
        this.month = month;
        this.items = List.copyOf(items);
    }
}
