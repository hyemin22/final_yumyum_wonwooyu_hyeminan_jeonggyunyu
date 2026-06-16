package com.yumyum.backend.chat.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class ChatSession {
    private Long id;
    private Long userId;
    private Long recipeId;
    private LocalDateTime createdAt;
}
