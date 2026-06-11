package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class RecipeSearchResponse {

    private final List<RecipeListItemResponse> items;

    @JsonProperty("match_count")
    private final long matchCount;

    @JsonProperty("related_tags")
    private final List<TagCountResponse> relatedTags;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    // 검색 결과와 전체 건수, 관련 태그, 다음 커서를 응답으로 구성한다
    public RecipeSearchResponse(
            List<RecipeListItemResponse> items,
            long matchCount,
            List<TagCountResponse> relatedTags,
            String nextCursor) {
        this.items = List.copyOf(items);
        this.matchCount = matchCount;
        this.relatedTags = List.copyOf(relatedTags);
        this.nextCursor = nextCursor;
    }
}
