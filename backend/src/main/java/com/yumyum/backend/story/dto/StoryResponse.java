package com.yumyum.backend.story.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.story.domain.Story;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class StoryResponse {

    private final Long id;
    private final String kind;
    private final String status;

    @JsonProperty("rendered_url")
    private final String renderedUrl;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    public StoryResponse(Story story, String renderedUrl) {
        this.id = story.getId();
        this.kind = story.getKind();
        this.status = story.getStatus();
        this.renderedUrl = renderedUrl;
        this.createdAt = story.getCreatedAt();
    }
}
