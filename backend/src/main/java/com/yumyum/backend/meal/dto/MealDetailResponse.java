package com.yumyum.backend.meal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.meal.domain.MealEntry;
import com.yumyum.backend.meal.domain.MealFoodItem;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class MealDetailResponse {

    private final Long id;
    private final String slot;

    @JsonProperty("slot_label")
    private final String slotLabel;

    @JsonProperty("photo_url")
    private final String photoUrl;

    private final String status;

    @JsonProperty("eaten_at")
    private final LocalDateTime eatenAt;

    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    private final List<MealFoodItemResponse> items;

    public MealDetailResponse(MealEntry entry, List<MealFoodItem> items, String photoUrl) {
        this.id = entry.getId();
        this.slot = entry.getSlot();
        this.slotLabel = entry.getSlotLabel();
        this.photoUrl = photoUrl;
        this.status = entry.getStatus();
        this.eatenAt = entry.getEatenAt();
        this.kcal = entry.getKcal();
        this.carbG = entry.getCarbG();
        this.proteinG = entry.getProteinG();
        this.fatG = entry.getFatG();
        this.items = items.stream().map(MealFoodItemResponse::new).toList();
    }
}
