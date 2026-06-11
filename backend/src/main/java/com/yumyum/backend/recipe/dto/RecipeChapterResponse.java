package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeChapter;
import lombok.Getter;

@Getter
public class RecipeChapterResponse {

    private final Long id;

    @JsonProperty("order_idx")
    private final Integer orderIdx;

    @JsonProperty("start_sec")
    private final Integer startSec;

    @JsonProperty("end_sec")
    private final Integer endSec;

    private final String title;

    @JsonProperty("thumbnail_url")
    private final String thumbnailUrl;

    // 영상의 재생 구간과 챕터 정보를 응답으로 구성한다.
    public RecipeChapterResponse(RecipeChapter chapter) {
        this.id = chapter.getId();
        this.orderIdx = chapter.getOrderIdx();
        this.startSec = chapter.getStartSec();
        this.endSec = chapter.getEndSec();
        this.title = chapter.getTitle();
        this.thumbnailUrl = chapter.getThumbnailUrl();
    }
}
