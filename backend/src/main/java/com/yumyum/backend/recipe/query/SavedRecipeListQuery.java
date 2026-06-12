package com.yumyum.backend.recipe.query;

import com.yumyum.backend.recipe.support.SavedRecipeCursor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class SavedRecipeListQuery {

    private final Long userId;
    private final String sort;
    private final SavedRecipeCursor cursor;
    private final int limit;
}
