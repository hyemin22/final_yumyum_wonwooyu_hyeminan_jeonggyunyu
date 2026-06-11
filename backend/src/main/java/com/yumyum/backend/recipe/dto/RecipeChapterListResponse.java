package com.yumyum.backend.recipe.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class RecipeChapterListResponse {

    private final List<RecipeChapterResponse> items;

    // 재생 순서대로 조회한 영상 챕터 목록을 응답으로 구성한다.
    public RecipeChapterListResponse(List<RecipeChapterResponse> items) {
        this.items = List.copyOf(items);
    }
}
