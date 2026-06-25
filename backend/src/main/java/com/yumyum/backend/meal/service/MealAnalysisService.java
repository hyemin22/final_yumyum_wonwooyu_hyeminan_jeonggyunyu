package com.yumyum.backend.meal.service;

import com.yumyum.backend.common.storage.PhotoStorage;
import com.yumyum.backend.meal.analyzer.MealAnalysisResult;
import com.yumyum.backend.meal.analyzer.MealAnalyzer;
import com.yumyum.backend.meal.analyzer.TransientGmsException;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.mapper.MealEntryMapper;
import com.yumyum.backend.recommendation.service.InsightService;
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
    private final InsightService insightService;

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
            regenerateDailyInsight(entry.getUserId());
        } catch (Exception e) {
            log.error("끼니 분석 실패: mealEntryId={}", mealEntryId, e);
            resultWriter.markFailed(mealEntryId);
            throw new IllegalStateException("끼니 분석 실패: mealEntryId=" + mealEntryId, e);
        }
    }

    // 분석 완료로 오늘 영양 데이터가 바뀌었으므로 daily 인사이트를 즉시 다시 생성한다.
    // GMS 호출이 실패해도 끼니 분석 자체는 이미 done으로 끝났으므로 로그만 남기고 삼킨다(베스트 에포트).
    private void regenerateDailyInsight(Long userId) {
        try {
            insightService.regenerateDaily(userId);
        } catch (Exception e) {
            log.warn("daily 인사이트 재생성 실패(끼니 분석 결과에는 영향 없음): userId={}", userId, e);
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
