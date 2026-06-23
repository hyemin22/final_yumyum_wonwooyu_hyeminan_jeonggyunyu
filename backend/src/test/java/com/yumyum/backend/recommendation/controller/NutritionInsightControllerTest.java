package com.yumyum.backend.recommendation.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.service.NutritionInsightService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NutritionInsightController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class NutritionInsightControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean NutritionInsightService nutritionInsightService;
    @MockitoBean JwtProvider jwtProvider;

    private static final long USER_ID = 3L;
    private static final String BEARER = "Bearer valid-token";

    @BeforeEach
    void stubJwt() {
        Claims claims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");
        when(claims.getSubject()).thenReturn(String.valueOf(USER_ID));
    }

    // 로그인 사용자의 일·주·월 인사이트를 반환한다.
    @Test
    @DisplayName("영양 인사이트 조회 성공 → 200")
    void getInsight_success() throws Exception {
        when(nutritionInsightService.getInsight(USER_ID))
                .thenReturn(new NutritionInsightResponse(
                        "오늘", "이번 주", "이번 달", LocalDateTime.of(2026, 6, 22, 9, 0)));

        mockMvc.perform(get("/insights")
                        .header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily").value("오늘"))
                .andExpect(jsonPath("$.weekly").value("이번 주"))
                .andExpect(jsonPath("$.monthly").value("이번 달"))
                .andExpect(jsonPath("$.generated_at").exists());

        verify(nutritionInsightService).getInsight(USER_ID);
    }

    // 인증 없이 조회하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("영양 인사이트 인증 없음 → 401")
    void getInsight_unauthenticated() throws Exception {
        mockMvc.perform(get("/insights"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(nutritionInsightService);
    }
}
