package com.yumyum.backend.recipe.extract;

/**
 * 자막(또는 다른 텍스트 소스)에서 레시피를 추출하는 전략 인터페이스.
 * 현재 구현: StubRecipeExtractor (테스트용), GmsRecipeExtractor (@Primary, Phase 4).
 */
public interface RecipeExtractor {

    /**
     * @param transcript 유튜브 자동자막 전문
     * @param title      영상 제목 (GMS 프롬프트 컨텍스트로 활용)
     * @return 추출된 레시피 데이터
     */
    RecipeExtraction extract(String transcript, String title);
}
