package com.yumyum.backend.meal.analyzer;

public interface MealAnalyzer {

    /**
     * 구현사항: AI 분석 원본(raw 응답)은 S3에 보관하고, 여기서는 파싱된 결과만 반환.
     * mealEntryId는 원본 응답을 S3에 키로 저장할 때 사용한다(분석 자체와는 무관).
     */
    MealAnalysisResult analyze(Long mealEntryId, String photoUrl);
}
