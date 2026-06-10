package com.yumyum.backend.recipe.query;

import com.yumyum.backend.recipe.support.RecipeCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
public class RecipeSearchQuery {

    private final String keyword;
    private final List<String> tags;
    private final List<String> difficulties;
    private final Integer maxMinutes;
    private final String sort;
    private final RecipeCursor cursor;
    private final int limit;
}
