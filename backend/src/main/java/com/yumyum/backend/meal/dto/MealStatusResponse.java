package com.yumyum.backend.meal.dto;

import lombok.Getter;

@Getter
public class MealStatusResponse {

    private final String status;

    public MealStatusResponse(String status) {
        this.status = status;
    }
}
