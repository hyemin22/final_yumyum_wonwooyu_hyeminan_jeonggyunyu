package com.yumyum.backend.recipe.query;

import com.yumyum.backend.recipe.support.MyRecipeCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class MyRecipeListQuery {

    private final Long userId;
    private final String sort;
    private final MyRecipeCursor cursor;
    private final int limit;
}
