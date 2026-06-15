package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class StoryCreateResponse {

    @JsonProperty("story_id")
    private final Long storyId;

    private final String status;

    public StoryCreateResponse(Long storyId, String status) {
        this.storyId = storyId;
        this.status = status;
    }
}
