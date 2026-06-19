package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MealAnalysisService {

    private final MealEntryMapper mealEntryMapper;
    private final MealAnalyzer mealAnalyzer;
    private final PhotoStorage photoStorage;
    private final MealAnalysisResultWriter resultWriter;

    // 트랜잭션 없이 실행 — DB 반영은 resultWriter의 별도 트랜잭션에서 처리
    @Async
    public void analyze(Long mealEntryId) {
        MealEntry entry = mealEntryMapper.findById(mealEntryId);
        if (entry == null) {
            return;
        }

        try {
            String photoUrl = photoStorage.toUrl(entry.getPhotoUrl());
            MealAnalysisResult result = mealAnalyzer.analyze(mealEntryId, photoUrl);
            resultWriter.saveResult(mealEntryId, result);
        } catch (Exception e) {
            log.error("끼니 분석 실패: mealEntryId={}", mealEntryId, e);
            resultWriter.markFailed(mealEntryId);
            throw new IllegalStateException("끼니 분석 실패: mealEntryId=" + mealEntryId, e);
        }
    }
}
