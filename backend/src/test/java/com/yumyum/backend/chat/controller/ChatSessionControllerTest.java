package com.yumyum.backend.chat.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.chat.dto.ChatSessionResponse;
import com.yumyum.backend.chat.service.ChatService;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.chat.domain.ChatSession;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatSessionController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ChatSessionControllerTest {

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

    // 인증 사용자가 레시피 챗봇 세션을 get-or-create하고 snake_case 응답을 받는다.
    @Test
    @DisplayName("챗봇 세션 get-or-create 성공 → 200")
    void getOrCreateSession_success() throws Exception {
        when(chatService.getOrCreateSession(USER_ID, 1L))
                .thenReturn(new ChatSessionResponse(session()));

        mockMvc.perform(post("/recipes/1/chat")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.recipe_id").value(1))
                .andExpect(jsonPath("$.created_at").exists());

        verify(chatService).getOrCreateSession(USER_ID, 1L);
    }

    // 인증 없이 호출하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("챗봇 세션 get-or-create 인증 없음 → 401")
    void getOrCreateSession_unauthenticated() throws Exception {
        mockMvc.perform(post("/recipes/1/chat"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(chatService);
    }

    // 세션 생성 대상 레시피가 없으면 공통 404 오류를 반환한다.
    @Test
    @DisplayName("챗봇 세션 get-or-create 대상 레시피 없음 → 404")
    void getOrCreateSession_recipeNotFound() throws Exception {
        when(chatService.getOrCreateSession(USER_ID, 1L))
                .thenThrow(new BusinessException(ErrorCode.RECIPE_NOT_FOUND));

        mockMvc.perform(post("/recipes/1/chat")
                        .header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RECIPE_NOT_FOUND"));
    }

    private ChatSession session() {
        ChatSession session = new ChatSession();
        session.setId(5L);
        session.setUserId(USER_ID);
        session.setRecipeId(1L);
        session.setCreatedAt(LocalDateTime.of(2026, 6, 10, 12, 0));
        return session;
    }
}
