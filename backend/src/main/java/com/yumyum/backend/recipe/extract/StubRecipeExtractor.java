package com.yumyum.backend.recipe.extract;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 개발/테스트용 스텁 추출기.
 * Phase 4에서 GmsRecipeExtractor(@Primary)가 추가되면 자동으로 교체된다.
 */
@Component
public class StubRecipeExtractor implements RecipeExtractor {

    @Override
    public RecipeExtraction extract(String transcript, String title) {
        return new RecipeExtraction(
                title,
                null,
                null,
                500,
                60f,
                25f,
                15f,
                30,
                "easy",
                List.of("한식", "간단", "자취"),
                List.of(
                        new ExtractedIngredient("김치", "150", "g"),
                        new ExtractedIngredient("참치캔", "1", "개")
                ),
                List.of(
                        new ExtractedStep("김치를 잘게 썬다.", 0, 5),
                        new ExtractedStep("참치와 함께 볶는다.", 5, 10)
                ),
                null // chapters
        );
    }
}
