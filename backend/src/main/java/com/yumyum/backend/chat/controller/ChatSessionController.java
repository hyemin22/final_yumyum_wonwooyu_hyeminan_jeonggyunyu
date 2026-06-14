package com.yumyum.backend.chat.controller;

import com.yumyum.backend.chat.dto.ChatSessionResponse;
import com.yumyum.backend.chat.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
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

    @Operation(
            summary = "레시피 챗봇 세션 get-or-create",
            description = "로그인 사용자와 레시피 조합으로 챗봇 세션을 조회하고, 없으면 새로 생성한다. "
                    + "(user, recipe) 조합당 세션은 하나만 존재하며, 이후 대화 내역 조회·메시지 전송은 여기서 받은 session id로 호출한다")
    @PostMapping("/{recipeId}/chat")
    public ResponseEntity<ChatSessionResponse> getOrCreateSession(
            @PathVariable Long recipeId,
            @AuthenticationPrincipal Long userId) {
        return ResponseEntity.ok(
                chatService.getOrCreateSession(userId, recipeId));
    }
}
