package com.yumyum.backend.meal.analyzer;

import org.springframework.stereotype.Component;

import java.util.List;

// 실제 AI 분석 연동 전 임시 구현 — 고정 추정치 반환. 연동 시 이 빈만 교체하면 됨
@Component
public class StubMealAnalyzer implements MealAnalyzer {

    @Override
    public MealAnalysisResult analyze(Long mealEntryId, String photoUrl) {
        List<EstimatedFoodItem> items = List.of(
                new EstimatedFoodItem("백미밥", 210f, 310, 68.6f, 5.6f, 0.6f),
                new EstimatedFoodItem("된장찌개", 250f, 110, 8.5f, 7.2f, 4.8f)
        );

        int kcal = items.stream().mapToInt(EstimatedFoodItem::getKcal).sum();
        float carbG = sumFloat(items, EstimatedFoodItem::getCarbG);
        float proteinG = sumFloat(items, EstimatedFoodItem::getProteinG);
        float fatG = sumFloat(items, EstimatedFoodItem::getFatG);

        return new MealAnalysisResult(kcal, carbG, proteinG, fatG, items);
    }

    private float sumFloat(List<EstimatedFoodItem> items, java.util.function.ToDoubleFunction<EstimatedFoodItem> extractor) {
        return (float) items.stream().mapToDouble(extractor).sum();
    }
}
