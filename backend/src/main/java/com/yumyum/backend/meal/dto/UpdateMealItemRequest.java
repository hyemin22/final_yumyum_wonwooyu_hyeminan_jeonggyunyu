package com.yumyum.backend.meal.dto;

import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateMealItemRequest {

    @Positive
    private Float grams;
}
