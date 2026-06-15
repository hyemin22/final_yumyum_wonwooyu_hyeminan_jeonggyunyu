package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.story.domain.Story;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
public class StoryResponse {

    private final Long id;
    private final String kind;
    private final LocalDate date;

    @JsonProperty("total_kcal")
    private final Integer totalKcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    private final List<StoryPhotoResponse> photos;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    public StoryResponse(Story story, List<StoryPhotoResponse> photos) {
        this.id = story.getId();
        this.kind = story.getKind();
        this.date = story.getStoryDate();
        this.totalKcal = story.getTotalKcal();
        this.carbG = story.getCarbG();
        this.proteinG = story.getProteinG();
        this.fatG = story.getFatG();
        this.photos = photos;
        this.createdAt = story.getCreatedAt();
    }
}
