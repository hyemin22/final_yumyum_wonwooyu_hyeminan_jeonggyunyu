package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class MonthlySummaryResponse {

    private final int year;
    private final int month;

    @JsonProperty("recorded_days")
    private final int recordedDays;

    private final NutritionResponse total;
    private final NutritionResponse average;

    @JsonProperty("balance_score")
    private final Integer balanceScore;

    private final List<DailySummaryResponse> calendar;

    @JsonProperty("six_month_trend")
    private final List<MonthlyTrendResponse> sixMonthTrend;

    // 월 합계와 평균, 달력, 6개월 추이를 월간 응답으로 구성한다.
    public MonthlySummaryResponse(
            int year,
            int month,
            int recordedDays,
            NutritionResponse total,
            NutritionResponse average,
            Integer balanceScore,
            List<DailySummaryResponse> calendar,
            List<MonthlyTrendResponse> sixMonthTrend) {
        this.year = year;
        this.month = month;
        this.recordedDays = recordedDays;
        this.total = total;
        this.average = average;
        this.balanceScore = balanceScore;
        this.calendar = List.copyOf(calendar);
        this.sixMonthTrend = List.copyOf(sixMonthTrend);
    }
}
