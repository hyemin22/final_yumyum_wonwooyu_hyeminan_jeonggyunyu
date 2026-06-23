package com.yumyum.backend.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;

// 홈·마이페이지용 일·주·월 영양 인사이트(당일 1회 생성 스냅샷).
@Getter
public class NutritionInsightResponse {

    private final String daily;
    private final String weekly;
    private final String monthly;

    @JsonProperty("generated_at")
    private final LocalDateTime generatedAt;

    public NutritionInsightResponse(String daily, String weekly, String monthly, LocalDateTime generatedAt) {
        this.daily = daily;
        this.weekly = weekly;
        this.monthly = monthly;
        this.generatedAt = generatedAt;
    }
}
