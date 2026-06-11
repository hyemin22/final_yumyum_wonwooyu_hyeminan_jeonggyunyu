package com.yumyum.backend.recipe.dto;

import lombok.Getter;

import java.util.List;

@Getter
public class TagListResponse {

    private final List<TagCountResponse> items;

    // 인기 태그 목록을 응답으로 구성한다
    public TagListResponse(List<TagCountResponse> items) {
        this.items = List.copyOf(items);
    }
}
