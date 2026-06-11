package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeDetail;
import com.yumyum.backend.recipe.query.RecipeIngredient;
import com.yumyum.backend.recipe.query.RecipeStep;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class RecipeDetailResponse {

    private final Long id;
    private final String title;
    private final String source;

    @JsonProperty("source_url")
    private final String sourceUrl;

    @JsonProperty("thumbnail_url")
    private final String thumbnailUrl;

    @JsonProperty("duration_sec")
    private final Integer durationSec;

    @JsonProperty("cook_minutes")
    private final Integer cookMinutes;

    private final String difficulty;

    @JsonProperty("save_count")
    private final Integer saveCount;

    private final String status;
    private final RecipeNutritionResponse nutrition;
    private final RecipeUploaderResponse uploader;
    private final List<String> tags;
    private final List<RecipeIngredientResponse> ingredients;
    private final List<RecipeStepResponse> steps;

    @JsonProperty("is_saved")
    private final boolean saved;

    @JsonProperty("is_owner")
    private final boolean owner;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    @JsonProperty("updated_at")
    private final LocalDateTime updatedAt;

    // 레시피 상세 데이터와 현재 사용자의 저장·소유 상태를 하나의 응답으로 구성한다.
    public RecipeDetailResponse(
            RecipeDetail recipe,
            List<String> tags,
            List<RecipeIngredient> ingredients,
            List<RecipeStep> steps,
            boolean saved,
            boolean owner) {
        this.id = recipe.getId();
        this.title = recipe.getTitle();
        this.source = recipe.getSource();
        this.sourceUrl = recipe.getSourceUrl();
        this.thumbnailUrl = recipe.getThumbnailUrl();
        this.durationSec = recipe.getDurationSec();
        this.cookMinutes = recipe.getCookMinutes();
        this.difficulty = recipe.getDifficulty();
        this.saveCount = recipe.getSaveCount();
        this.status = recipe.getStatus();
        this.nutrition = new RecipeNutritionResponse(recipe);
        this.uploader = recipe.getUploaderId() == null
                ? null
                : new RecipeUploaderResponse(recipe);
        this.tags = List.copyOf(tags);
        this.ingredients = ingredients.stream()
                .map(RecipeIngredientResponse::new)
                .toList();
        this.steps = steps.stream()
                .map(RecipeStepResponse::new)
                .toList();
        this.saved = saved;
        this.owner = owner;
        this.createdAt = recipe.getCreatedAt();
        this.updatedAt = recipe.getUpdatedAt();
    }
}
