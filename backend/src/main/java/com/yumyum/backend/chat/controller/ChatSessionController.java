package com.yumyum.backend.chat.controller;

import com.yumyum.backend.chat.dto.ChatSessionResponse;
import com.yumyum.backend.chat.service.ChatService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/recipes")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ChatSessionController {

    private final ChatService chatService;

    // 레시피에 대한 챗봇 세션을 조회하고 없으면 새로 생성한다.
    @PostMapping("/{recipeId}/chat")
    public ResponseEntity<ChatSessionResponse> getOrCreateSession(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                chatService.getOrCreateSession(userId, recipeId));
    }
}
