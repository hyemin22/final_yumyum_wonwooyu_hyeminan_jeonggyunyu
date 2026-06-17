package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.statistics.domain.DailySummary;
import lombok.Getter;

import java.time.LocalDate;

@Getter
public class DailySummaryResponse {

    private final LocalDate date;
    private final NutritionResponse nutrition;

    @JsonProperty("balance_score")
    private final Integer balanceScore;

    // 날짜와 영양 합계, 균형 점수를 일간 응답으로 구성한다.
    public DailySummaryResponse(
            LocalDate date,
            NutritionResponse nutrition,
            Integer balanceScore) {
        this.date = date;
        this.nutrition = nutrition;
        this.balanceScore = balanceScore;
    }

    // 일간 통계가 없으면 영양값이 0인 날짜 응답을 생성한다.
    public static DailySummaryResponse from(
            LocalDate date,
            DailySummary summary,
            User user) {
        if (summary == null) {
            return new DailySummaryResponse(
                    date,
                    new NutritionResponse(0, 0, 0, 0, user),
                    null);
        }

        return new DailySummaryResponse(
                date,
                new NutritionResponse(
                        summary.getKcalTotal(),
                        summary.getCarbG(),
                        summary.getProteinG(),
                        summary.getFatG(),
                        user),
                summary.getBalanceScore());
    }
}
