package com.yumyum.backend.meal.analyzer;

public interface MealAnalyzer {

    /**
     * 구현사항: AI 분석 원본(raw 응답)은 S3에 보관하고, 여기서는 파싱된 결과만 반환
     */
    MealAnalysisResult analyze(String photoUrl);
}
