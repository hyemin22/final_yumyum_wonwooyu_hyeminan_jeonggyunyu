package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.analyzer.TransientGmsException;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MealAnalysisService {

    // GMS 5xx·timeout 같은 일시적 실패만 재시도한다. 잘못된 응답·비음식 사진 등은
    // 재시도해도 같은 결과가 나오므로 즉시 실패 처리한다(TransientGmsException으로 구분).
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_BACKOFF_MS = 200;

    private final MealEntryMapper mealEntryMapper;
    private final MealAnalyzer mealAnalyzer;
    private final PhotoStorage photoStorage;
    private final MealAnalysisResultWriter resultWriter;
    private final FoodMatchService foodMatchService;

    // 트랜잭션 없이 실행 — DB 반영은 resultWriter의 별도 트랜잭션에서 처리
    @Async
    public void analyze(Long mealEntryId) {
        MealEntry entry = mealEntryMapper.findById(mealEntryId);
        if (entry == null) {
            return;
        }

        try {
            String photoUrl = photoStorage.toUrl(entry.getPhotoUrl());
            MealAnalysisResult result = analyzeWithRetry(mealEntryId, photoUrl);
            // food 마스터 매칭은 외부 임베딩 호출을 동반하므로, DB 트랜잭션(saveResult) 밖에서 미리 해결한다.
            List<Long> matchedFoodIds = foodMatchService.matchAll(result.getItems());
            resultWriter.saveResult(mealEntryId, result, matchedFoodIds);
        } catch (Exception e) {
            log.error("끼니 분석 실패: mealEntryId={}", mealEntryId, e);
            resultWriter.markFailed(mealEntryId);
            throw new IllegalStateException("끼니 분석 실패: mealEntryId=" + mealEntryId, e);
        }
    }

    private MealAnalysisResult analyzeWithRetry(Long mealEntryId, String photoUrl) {
        for (int attempt = 1; ; attempt++) {
            try {
                return mealAnalyzer.analyze(mealEntryId, photoUrl);
            } catch (TransientGmsException e) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw e;
                }
                log.warn("GMS 일시적 실패, {}/{}번째 재시도: mealEntryId={}",
                        attempt, MAX_ATTEMPTS, mealEntryId, e);
                sleep(RETRY_BACKOFF_MS * attempt);
            }
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("재시도 대기 중 인터럽트됨", e);
        }
    }
}
