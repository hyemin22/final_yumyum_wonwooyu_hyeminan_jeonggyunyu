package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

@Getter
public class StoryStatusResponse {

    private final String status;

    @JsonProperty("rendered_url")
    private final String renderedUrl;

    public StoryStatusResponse(String status, String renderedUrl) {
        this.status = status;
        this.renderedUrl = renderedUrl;
    }
}
