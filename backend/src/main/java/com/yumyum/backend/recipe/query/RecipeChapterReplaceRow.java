package com.yumyum.backend.recipe.query;

public record RecipeChapterReplaceRow(
        Integer orderIdx,
        Integer startSec,
        Integer endSec,
        String title,
        String thumbnailUrl
) {
}
