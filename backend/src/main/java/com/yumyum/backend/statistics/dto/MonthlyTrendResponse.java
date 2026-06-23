package com.yumyum.backend.statistics.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class MonthlyTrendResponse {

    private final int year;
    private final int month;

    @JsonProperty("kcal_achievement_rate")
    private final Integer kcalAchievementRate;

    @JsonProperty("balance_score")
    private final Integer balanceScore;

    // 한 달의 기록일 수와 일평균 열량, 균형 점수를 추이 응답으로 구성한다.
    public MonthlyTrendResponse(
            int year,
            int month,
            Integer kcalAchievementRate,
            Integer balanceScore) {
        this.year = year;
        this.month = month;
        this.kcalAchievementRate = kcalAchievementRate;
        this.balanceScore = balanceScore;
    }
}
