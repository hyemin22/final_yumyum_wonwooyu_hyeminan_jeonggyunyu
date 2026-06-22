package com.yumyum.backend.recommendation.ai;

import com.yumyum.backend.statistics.domain.DailySummary;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;

// 영양 인사이트 생성 입력 — 오늘/이번주/이번달 일별 요약 구간(서비스가 잘라서 전달).
@Getter
@RequiredArgsConstructor
public class NutritionInsightContext {

    private final LocalDate today;
    private final LocalDate weekStart;
    private final LocalDate monthStart;
    private final List<DailySummary> todaySummaries;
    private final List<DailySummary> weekSummaries;
    private final List<DailySummary> monthSummaries;
}
