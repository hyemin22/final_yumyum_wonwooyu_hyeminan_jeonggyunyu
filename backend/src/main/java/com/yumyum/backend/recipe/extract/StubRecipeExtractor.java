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
                "medium",
                List.of("한식", "스텁"),
                List.of(
                        new ExtractedIngredient("재료1", "100", "g"),
                        new ExtractedIngredient("재료2", "2", "개")),
                List.of(
                        new ExtractedStep("1단계: 재료를 준비한다."),
                        new ExtractedStep("2단계: 조리한다."))
        );
    }
}
