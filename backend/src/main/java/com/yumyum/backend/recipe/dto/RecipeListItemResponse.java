package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeListItem;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class RecipeListItemResponse {

    private final Long id;
    private final String title;

    @JsonProperty("thumbnail_url")
    private final String thumbnailUrl;

    private final String source;

    @JsonProperty("duration_sec")
    private final Integer durationSec;

    @JsonProperty("cook_minutes")
    private final Integer cookMinutes;

    private final String difficulty;
    private final Integer kcal;

    @JsonProperty("save_count")
    private final Integer saveCount;

    private final List<String> tags;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    // 레시피 조회 결과와 태그 목록을 피드 카드 응답으로 변환한다
    public RecipeListItemResponse(RecipeListItem recipe, List<String> tags) {
        this.id = recipe.getId();
        this.title = recipe.getTitle();
        this.thumbnailUrl = recipe.getThumbnailUrl();
        this.source = recipe.getSource();
        this.durationSec = recipe.getDurationSec();
        this.cookMinutes = recipe.getCookMinutes();
        this.difficulty = recipe.getDifficulty();
        this.kcal = recipe.getKcal();
        this.saveCount = recipe.getSaveCount();
        this.tags = List.copyOf(tags);
        this.createdAt = recipe.getCreatedAt();
    }
}
