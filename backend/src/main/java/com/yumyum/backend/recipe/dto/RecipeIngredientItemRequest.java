package com.yumyum.backend.recipe.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeIngredientItemRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Positive
    private Float amount;

    @Size(max = 20)
    private String unit;
}
