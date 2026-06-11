package com.yumyum.backend.recipe.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class RecipeSuggestionListResponse {

    private final List<RecipeSuggestionResponse> items;

    // 자동완성 검색어 목록을 응답으로 구성한다
    public RecipeSuggestionListResponse(List<RecipeSuggestionResponse> items) {
        this.items = List.copyOf(items);
    }
}
