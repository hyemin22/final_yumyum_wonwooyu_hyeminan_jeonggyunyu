package com.yumyum.backend.statistics.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class TopFoodsResponse {

    private final int year;
    private final int month;
    private final List<TopFoodItemResponse> items;

    // 요청 연월과 상위 음식 목록을 응답으로 구성한다.
    public TopFoodsResponse(
            int year,
            int month,
            List<TopFoodItemResponse> items) {
        this.year = year;
        this.month = month;
        this.items = List.copyOf(items);
    }
}
