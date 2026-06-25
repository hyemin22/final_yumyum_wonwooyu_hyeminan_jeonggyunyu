package com.yumyum.backend.recipe.extract;

import java.util.List;

/**
 * RecipeExtractor가 자막에서 추출한 레시피 전체.
 * title/thumbnail/durationSec은 파이썬 게이트웨이에서 받아온 값을 워커가 채워 넘긴다.
 */
public record RecipeExtraction(
        String title,
        String thumbnailUrl,
        Integer durationSec,
        Integer kcal,
        Float carbG,
        Float proteinG,
        Float fatG,
        Integer cookMinutes,
        String difficulty,          // easy / medium / hard
        List<String> tags,
        List<ExtractedIngredient> ingredients,
        List<ExtractedStep> steps,
        List<com.yumyum.backend.recipe.youtube.TranscriptChapter> chapters
) {
}
