package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RecipeIngredient {

    private Long id;
    private String name;
    private Float amount;
    private String unit;
    private Integer orderIdx;
}
