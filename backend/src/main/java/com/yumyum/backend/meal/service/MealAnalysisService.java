package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.meal.mapper.MealFoodItemMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MealAnalysisService {

    private final MealEntryMapper mealEntryMapper;
    private final MealFoodItemMapper mealFoodItemMapper;
    private final MealAnalyzer mealAnalyzer;
    private final PhotoStorage photoStorage;

    @Async
    @Transactional
    public void analyze(Long mealEntryId) {
        MealEntry entry = mealEntryMapper.findById(mealEntryId);
        if (entry == null) {
            return;
        }

        try {
            String photoUrl = photoStorage.toUrl(entry.getPhotoUrl());
            MealAnalysisResult result = mealAnalyzer.analyze(photoUrl);
            for (EstimatedFoodItem estimated : result.getItems()) {
                mealFoodItemMapper.insert(toAiEstimatedItem(mealEntryId, estimated));
            }

            entry.setStatus("done");
            entry.setKcal(result.getKcal());
            entry.setCarbG(result.getCarbG());
            entry.setProteinG(result.getProteinG());
            entry.setFatG(result.getFatG());
            mealEntryMapper.updateAnalysisResult(entry);
        } catch (Exception e) {
            log.error("끼니 분석 실패: mealEntryId={}", mealEntryId, e);
            markFailed(mealEntryId);
            // 위에서 삽입한 음식 항목은 이 트랜잭션 롤백과 함께 취소됨
            throw new IllegalStateException("끼니 분석 실패: mealEntryId=" + mealEntryId, e);
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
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
