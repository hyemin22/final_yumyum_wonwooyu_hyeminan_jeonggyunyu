package com.yumyum.backend.chat.controller;

import com.yumyum.backend.chat.dto.ChatMessageListResponse;
import com.yumyum.backend.chat.dto.ChatMessageResponse;
import com.yumyum.backend.chat.dto.SendMessageRequest;
import com.yumyum.backend.chat.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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

    @Operation(
            summary = "챗봇 대화 내역 조회",
            description = "본인 소유 세션의 대화 내역을 오래된 순으로 커서 페이지네이션 조회한다. "
                    + "cursor를 생략하면 첫 페이지(가장 오래된 메시지부터)를 반환하고, "
                    + "응답의 next_cursor를 다음 요청의 cursor로 전달하면 이어서 조회할 수 있다. limit 기본값 20, 최대 100")
    @GetMapping("/{sessionId}/messages")
    public ResponseEntity<ChatMessageListResponse> getMessages(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "이전 응답의 next_cursor 값") @RequestParam(required = false) String cursor,
            @Parameter(description = "페이지 크기(1~100, 기본 20)") @RequestParam(required = false) Integer limit) {
        return ResponseEntity.ok(
                chatService.getMessages(userId, sessionId, cursor, limit));
    }

    @Operation(
            summary = "챗봇 메시지 전송",
            description = "사용자 질문을 user 메시지로 저장하고, 레시피 정보(재료·조리 단계)와 최근 대화 이력을 컨텍스트로 AI(gpt-4o-mini, GMS 경유) 응답을 생성해 "
                    + "assistant 메시지로 함께 저장한 뒤 그 응답 메시지를 반환한다")
    @PostMapping("/{sessionId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.ok(
                chatService.sendMessage(userId, sessionId, request));
    }
}
