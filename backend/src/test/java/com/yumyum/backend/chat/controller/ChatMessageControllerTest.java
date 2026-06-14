package com.yumyum.backend.chat.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.chat.domain.ChatMessage;
import com.yumyum.backend.chat.dto.ChatMessageListResponse;
import com.yumyum.backend.chat.dto.ChatMessageResponse;
import com.yumyum.backend.chat.service.ChatService;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatMessageController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ChatMessageControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean ChatService chatService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    // 각 테스트에서 사용할 인증된 사용자 JWT 정보를 구성한다.
    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token"))
                .thenReturn(claims);
        when(claims.get("type", String.class))
                .thenReturn("access");
        when(claims.getSubject())
                .thenReturn(String.valueOf(USER_ID));
    }

    // 인증 사용자의 대화 내역을 시간순·snake_case 응답으로 반환한다.
    @Test
    @DisplayName("대화 내역 조회 성공 → 200")
    void getMessages_success() throws Exception {
        when(chatService.getMessages(USER_ID, 5L, null, null))
                .thenReturn(new ChatMessageListResponse(
                        List.of(new ChatMessageResponse(message("assistant", "안녕하세요"))),
                        "next-cursor"));

        mockMvc.perform(get("/chat/sessions/5/messages")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].role").value("assistant"))
                .andExpect(jsonPath("$.items[0].content").value("안녕하세요"))
                .andExpect(jsonPath("$.next_cursor").value("next-cursor"));

        verify(chatService).getMessages(USER_ID, 5L, null, null);
    }

    // 커서·페이지 크기 쿼리 파라미터를 서비스에 그대로 전달한다.
    @Test
    @DisplayName("대화 내역 조회 — 커서·limit 파라미터 전달")
    void getMessages_parameters() throws Exception {
        when(chatService.getMessages(USER_ID, 5L, "cursor-value", 10))
                .thenReturn(new ChatMessageListResponse(List.of(), null));

        mockMvc.perform(get("/chat/sessions/5/messages")
                        .header("Authorization", BEARER)
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "10"))
                .andExpect(status().isOk());

        verify(chatService).getMessages(USER_ID, 5L, "cursor-value", 10);
    }

    // 인증 없이 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("대화 내역 조회 인증 없음 → 401")
    void getMessages_unauthenticated() throws Exception {
        mockMvc.perform(get("/chat/sessions/5/messages"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(chatService);
    }

    // 본인 소유가 아닌 세션을 조회하면 공통 404 오류를 반환한다.
    @Test
    @DisplayName("대화 내역 조회 — 세션 없음 → 404")
    void getMessages_sessionNotFound() throws Exception {
        when(chatService.getMessages(USER_ID, 5L, null, null))
                .thenThrow(new BusinessException(ErrorCode.CHAT_SESSION_NOT_FOUND));

        mockMvc.perform(get("/chat/sessions/5/messages")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHAT_SESSION_NOT_FOUND"));
    }

    // 사용자 질문을 전송하면 AI 응답 메시지를 snake_case 응답으로 반환한다.
    @Test
    @DisplayName("메시지 전송 성공 → 200")
    void sendMessage_success() throws Exception {
        when(chatService.sendMessage(eq(USER_ID), eq(5L), argThat(req -> "재료가 뭐야?".equals(req.getContent()))))
                .thenReturn(new ChatMessageResponse(message("assistant", "AI 응답")));

        mockMvc.perform(post("/chat/sessions/5/messages")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "재료가 뭐야?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("assistant"))
                .andExpect(jsonPath("$.content").value("AI 응답"));
    }

    // 빈 질문은 서비스 호출 전에 거부된다.
    @Test
    @DisplayName("메시지 전송 — 빈 content → 400 INVALID_INPUT")
    void sendMessage_blankContent() throws Exception {
        mockMvc.perform(post("/chat/sessions/5/messages")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": ""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(chatService);
    }

    // 너무 긴 질문은 AI 호출 전에 거부된다.
    @Test
    @DisplayName("메시지 전송 — content 2000자 초과 → 400 INVALID_INPUT")
    void sendMessage_tooLongContent() throws Exception {
        String tooLong = "가".repeat(2001);

        mockMvc.perform(post("/chat/sessions/5/messages")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(chatService);
    }

    // 인증 없이 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("메시지 전송 인증 없음 → 401")
    void sendMessage_unauthenticated() throws Exception {
        mockMvc.perform(post("/chat/sessions/5/messages")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "질문"}
                                """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(chatService);
    }

    // 본인 소유가 아닌 세션에는 메시지를 보낼 수 없다.
    @Test
    @DisplayName("메시지 전송 — 세션 없음 → 404")
    void sendMessage_sessionNotFound() throws Exception {
        when(chatService.sendMessage(eq(USER_ID), eq(5L), any()))
                .thenThrow(new BusinessException(ErrorCode.CHAT_SESSION_NOT_FOUND));

        mockMvc.perform(post("/chat/sessions/5/messages")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "질문"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHAT_SESSION_NOT_FOUND"));
    }

    private ChatMessage message(String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setId(1L);
        message.setSessionId(5L);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return message;
    }
}
