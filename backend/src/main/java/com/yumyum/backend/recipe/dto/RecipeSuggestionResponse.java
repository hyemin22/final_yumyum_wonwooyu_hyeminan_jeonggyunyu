package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeSuggestion;
import lombok.Getter;

@Getter
public class RecipeSuggestionResponse {

    private final String keyword;

    @JsonProperty("match_count")
    private final Long matchCount;

    // 제목 자동완성 집계 결과를 응답으로 변환한다
    public RecipeSuggestionResponse(RecipeSuggestion suggestion) {
        this.keyword = suggestion.getKeyword();
        this.matchCount = suggestion.getMatchCount();
    }
}
