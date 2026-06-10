package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class RecipeIngredientReplaceRow {

    private final String name;
    private final Float amount;
    private final String unit;
    private final Integer orderIdx;
}
