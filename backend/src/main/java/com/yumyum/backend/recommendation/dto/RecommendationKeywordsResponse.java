package com.yumyum.backend.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class RecommendationKeywordsResponse {

    private final List<String> keywords;
    private final String insight;

    // 이번 주(지난 7일) 영양 밸런스 — 탄·단·지 목표 대비 달성률. 목표 미설정·기록 없음이면 빈 배열.
    private final List<NutritionBalanceItem> balance;

    @JsonProperty("generated_at")
    private final LocalDateTime generatedAt;

    public RecommendationKeywordsResponse(
            List<String> keywords,
            String insight,
            List<NutritionBalanceItem> balance,
            LocalDateTime generatedAt) {
        this.keywords = List.copyOf(keywords);
        this.insight = insight;
        this.balance = List.copyOf(balance);
        this.generatedAt = generatedAt;
    }
}
