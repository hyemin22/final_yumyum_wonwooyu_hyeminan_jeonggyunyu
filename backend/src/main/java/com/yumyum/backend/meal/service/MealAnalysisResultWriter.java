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

import java.util.List;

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

    // matchedFoodIds는 result.getItems()와 같은 크기·순서이며, 임베딩 유사도로 연결된 food.id다(미매칭은 null).
    @Transactional
    public void saveResult(Long mealEntryId, MealAnalysisResult result, List<Long> matchedFoodIds) {
        MealEntry entry = mealEntryMapper.findById(mealEntryId);
        if (entry == null) {
            return;
        }

        List<EstimatedFoodItem> items = result.getItems();
        for (int i = 0; i < items.size(); i++) {
            Long foodId = matchedFoodIds == null ? null : matchedFoodIds.get(i);
            mealFoodItemMapper.insert(toAiEstimatedItem(mealEntryId, items.get(i), foodId));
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

    // 영양 값은 AI 추정치를 그대로 쓰고, food_id는 임베딩 매칭 결과만 부가로 연결한다(없으면 NULL).
    private MealFoodItem toAiEstimatedItem(Long mealEntryId, EstimatedFoodItem estimated, Long foodId) {
        MealFoodItem item = new MealFoodItem();
        item.setMealEntryId(mealEntryId);
        item.setFoodId(foodId);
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
