package com.yumyum.backend.meal.dto;

import lombok.Getter;

import java.util.List;

// 관련도 랭킹(prefix→부분일치→시맨틱) 기반이라 커서 페이징을 지원하지 않는다 — 항상 단일 페이지.
@Getter
public class FoodSearchResponse {

    private final List<FoodResponse> foods;

    public FoodSearchResponse(List<FoodResponse> foods) {
        this.foods = foods;
    }
}
