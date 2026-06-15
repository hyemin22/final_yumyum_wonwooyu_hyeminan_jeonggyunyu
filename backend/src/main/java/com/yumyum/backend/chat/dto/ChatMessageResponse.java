package com.yumyum.backend.chat.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.chat.domain.ChatMessage;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class ChatMessageResponse {

    private final String role;
    private final String content;

    @JsonProperty("created_at")
    private final LocalDateTime createdAt;

    public ChatMessageResponse(ChatMessage message) {
        this.role = message.getRole();
        this.content = message.getContent();
        this.createdAt = message.getCreatedAt();
    }
}
