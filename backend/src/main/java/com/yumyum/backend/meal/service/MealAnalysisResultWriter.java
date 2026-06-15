package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import com.yumyum.backend.statistics.service.SummaryAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// MealAnalysisService.analyze()는 트랜잭션 없이 AI 분석(외부 호출)을 수행하고,
// 그 결과를 DB에 반영하는 부분만 이 클래스의 별도 트랜잭션에서 처리한다.
// analyze() 자체가 트랜잭션을 들고 있으면, 분석 실패 시 markFailed()의 UPDATE가
// 이미 INSERT된 meal_food_item이 참조 중인 meal_entry 행에 대해 서로 잠금 대기하게 된다.
@Component
@RequiredArgsConstructor
public class MealAnalysisResultWriter {

    private final MealEntryMapper mealEntryMapper;
    private final MealFoodItemMapper mealFoodItemMapper;
    private final SummaryAggregationService summaryAggregationService;

    @Transactional
    public void saveResult(Long mealEntryId, MealAnalysisResult result) {
        MealEntry entry = mealEntryMapper.findById(mealEntryId);
        if (entry == null) {
            return;
        }

        for (EstimatedFoodItem estimated : result.getItems()) {
            mealFoodItemMapper.insert(toAiEstimatedItem(mealEntryId, estimated));
        }

        entry.setStatus("done");
        entry.setKcal(result.getKcal());
        entry.setCarbG(result.getCarbG());
        entry.setProteinG(result.getProteinG());
        entry.setFatG(result.getFatG());
        mealEntryMapper.updateAnalysisResult(entry);
        summaryAggregationService.recalculateForDate(
                entry.getUserId(),
                entry.getEatenAt().toLocalDate());
    }

    @Transactional
    public void markFailed(Long mealEntryId) {
        mealEntryMapper.updateStatus(mealEntryId, "failed");
    }

    private MealFoodItem toAiEstimatedItem(Long mealEntryId, EstimatedFoodItem estimated) {
        MealFoodItem item = new MealFoodItem();
        item.setMealEntryId(mealEntryId);
        item.setName(estimated.getName());
        item.setGrams(estimated.getGrams());
        item.setKcal(estimated.getKcal());
        item.setCarbG(estimated.getCarbG());
        item.setProteinG(estimated.getProteinG());
        item.setFatG(estimated.getFatG());
        item.setIsAiEstimated(true);
        return item;
    }
}
