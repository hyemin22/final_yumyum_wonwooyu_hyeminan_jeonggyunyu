package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class StoryListResponse {

    private final List<StoryResponse> items;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    // 현재 페이지의 스토리 목록과 다음 페이지 커서를 응답으로 구성한다
    public StoryListResponse(List<StoryResponse> items, String nextCursor) {
        this.items = List.copyOf(items);
        this.nextCursor = nextCursor;
    }
}
