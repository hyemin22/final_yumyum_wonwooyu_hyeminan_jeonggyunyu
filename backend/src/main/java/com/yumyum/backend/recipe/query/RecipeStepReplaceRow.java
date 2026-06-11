package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class RecipeStepReplaceRow {

    private final String text;
    private final Integer orderIdx;
}
