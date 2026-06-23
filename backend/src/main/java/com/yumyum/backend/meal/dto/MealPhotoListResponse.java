package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

import java.util.List;

@Getter
public class MealPhotoListResponse {

    private final List<MealPhotoResponse> items;

    @JsonProperty("next_cursor")
    private final String nextCursor;

    // 현재 페이지의 내 사진 목록과 다음 페이지 커서를 응답으로 구성한다.
    public MealPhotoListResponse(List<MealPhotoResponse> items, String nextCursor) {
        this.items = List.copyOf(items);
        this.nextCursor = nextCursor;
    }
}
