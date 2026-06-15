package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class StoryPhotoResponse {

    @JsonProperty("meal_entry_id")
    private final Long mealEntryId;

    @JsonProperty("photo_url")
    private final String photoUrl;

    @JsonProperty("order_idx")
    private final int orderIdx;

    public StoryPhotoResponse(Long mealEntryId, String photoUrl, int orderIdx) {
        this.mealEntryId = mealEntryId;
        this.photoUrl = photoUrl;
        this.orderIdx = orderIdx;
    }
}
