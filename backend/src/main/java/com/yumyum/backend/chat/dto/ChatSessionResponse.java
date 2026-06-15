package com.yumyum.backend.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.chat.domain.ChatSession;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ChatSessionResponse {

    private final Long id;

    @JsonProperty("recipe_id")
    private final Long recipeId;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    public ChatSessionResponse(ChatSession session) {
        this.id = session.getId();
        this.recipeId = session.getRecipeId();
        this.createdAt = session.getCreatedAt();
    }
}
