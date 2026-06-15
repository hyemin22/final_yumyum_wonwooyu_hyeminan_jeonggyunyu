package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
public class WeeklySummaryResponse {

    @JsonProperty("week_start")
    private final LocalDate weekStart;

    @JsonProperty("week_end")
    private final LocalDate weekEnd;

    private final NutritionResponse total;

    @JsonProperty("balance_score")
    private final Integer balanceScore;

    private final List<DailySummaryResponse> days;

    // 주간 범위와 합계, 일별 통계를 주간 응답으로 구성한다.
    public WeeklySummaryResponse(
            LocalDate weekStart,
            LocalDate weekEnd,
            NutritionResponse total,
            Integer balanceScore,
            List<DailySummaryResponse> days) {
        this.weekStart = weekStart;
        this.weekEnd = weekEnd;
        this.total = total;
        this.balanceScore = balanceScore;
        this.days = List.copyOf(days);
    }
}
