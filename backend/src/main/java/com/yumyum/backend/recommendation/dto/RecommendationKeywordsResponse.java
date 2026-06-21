package com.yumyum.backend.recommendation.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class RecommendationKeywordsResponse {

    private final List<String> keywords;
    private final String insight;

    @JsonProperty("generated_at")
    private final LocalDateTime generatedAt;

    public RecommendationKeywordsResponse(List<String> keywords, String insight, LocalDateTime generatedAt) {
        this.keywords = List.copyOf(keywords);
        this.insight = insight;
        this.generatedAt = generatedAt;
    }
}
