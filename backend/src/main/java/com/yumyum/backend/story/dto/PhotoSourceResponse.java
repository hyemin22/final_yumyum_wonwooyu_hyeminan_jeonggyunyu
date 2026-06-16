package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.meal.dto.MealSummaryResponse;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class PhotoSourceResponse {

    @JsonProperty("meal_entry_id")
    private final Long mealEntryId;

    private final String slot;

    @JsonProperty("slot_label")
    private final String slotLabel;

    @JsonProperty("photo_url")
    private final String photoUrl;

    @JsonProperty("eaten_at")
    private final LocalDateTime eatenAt;

    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    public PhotoSourceResponse(MealSummaryResponse meal) {
        this.mealEntryId = meal.getId();
        this.slot = meal.getSlot();
        this.slotLabel = meal.getSlotLabel();
        this.photoUrl = meal.getPhotoUrl();
        this.eatenAt = meal.getEatenAt();
        this.kcal = meal.getKcal();
        this.carbG = meal.getCarbG();
        this.proteinG = meal.getProteinG();
        this.fatG = meal.getFatG();
    }
}
