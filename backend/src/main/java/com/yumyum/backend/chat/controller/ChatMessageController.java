package com.yumyum.backend.chat.controller;

import com.yumyum.backend.chat.dto.ChatMessageListResponse;
import com.yumyum.backend.chat.dto.ChatMessageResponse;
import com.yumyum.backend.chat.dto.SendMessageRequest;
import com.yumyum.backend.chat.service.ChatService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/chat/sessions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ChatMessageController {

    private final ChatService chatService;

    // 본인 소유 세션의 대화 내역을 오래된 순으로 커서 페이지네이션 조회한다.
    @GetMapping("/{sessionId}/messages")
    public ResponseEntity<ChatMessageListResponse> getMessages(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                chatService.getMessages(userId, sessionId, cursor, limit));
    }

    // 사용자 질문을 전송하고 AI 응답 메시지를 반환한다.
    @PostMapping("/{sessionId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(
                chatService.sendMessage(userId, sessionId, request));
    }
}
