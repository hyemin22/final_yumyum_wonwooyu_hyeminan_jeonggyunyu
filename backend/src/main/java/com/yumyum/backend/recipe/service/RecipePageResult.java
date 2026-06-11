package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.dto.RecipeListItemResponse;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Getter
@RequiredArgsConstructor
class RecipePageResult {

    private final List<RecipeListItemResponse> items;
    private final String nextCursor;
}
