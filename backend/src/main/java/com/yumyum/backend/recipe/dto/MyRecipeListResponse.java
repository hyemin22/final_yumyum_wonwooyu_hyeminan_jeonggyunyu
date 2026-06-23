package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class MyRecipeListResponse {

    private final List<MyRecipeListItemResponse> items;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    // 현재 페이지의 내 영상 목록과 다음 페이지 커서를 응답으로 구성한다.
    public MyRecipeListResponse(List<MyRecipeListItemResponse> items, String nextCursor) {
        this.items = List.copyOf(items);
        this.nextCursor = nextCursor;
    }
}
