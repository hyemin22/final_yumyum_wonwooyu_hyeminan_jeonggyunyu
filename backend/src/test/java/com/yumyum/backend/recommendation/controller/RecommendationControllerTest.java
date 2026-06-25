package com.yumyum.backend.recommendation.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.service.RecommendationKeywordService;
import com.yumyum.backend.recommendation.service.RecommendationService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecommendationController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RecommendationControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean RecommendationService recommendationService;
    @MockitoBean RecommendationKeywordService recommendationKeywordService;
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

    // 인증 없이 추천 목록을 요청하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("추천 목록 인증 없음 → 401")
    void getRecommendations_인증없음_401() throws Exception {
        mockMvc.perform(get("/recommendations"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(recommendationService);
    }

    // 인증된 사용자의 추천 목록 요청을 기본 파라미터로 서비스에 전달한다.
    @Test
    @DisplayName("추천 목록 기본 조회 → 200")
    void getRecommendations_기본조회_200() throws Exception {
        when(recommendationService.getRecommendations(
                eq(USER_ID), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(new RecipeListResponse(List.of(), null));

        mockMvc.perform(get("/recommendations").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.next_cursor").isEmpty());

        verify(recommendationService).getRecommendations(
                USER_ID, null, null, null, null, null, null, null);
    }

    // 쿼리 파라미터(max_minutes·difficulty·exclude·sort·window·cursor·limit)를 그대로 서비스에 전달한다.
    @Test
    @DisplayName("추천 목록 쿼리 파라미터 전달")
    void getRecommendations_파라미터전달() throws Exception {
        when(recommendationService.getRecommendations(
                eq(USER_ID), eq(30), eq("easy"), eq(List.of("1", "2")), eq("latest"), eq("daily"),
                eq("cursor-value"), eq(10)))
                .thenReturn(new RecipeListResponse(List.of(), "next"));

        mockMvc.perform(get("/recommendations")
                        .header("Authorization", BEARER)
                        .param("max_minutes", "30")
                        .param("difficulty", "easy")
                        .param("exclude", "1", "2")
                        .param("sort", "latest")
                        .param("window", "daily")
                        .param("cursor", "cursor-value")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.next_cursor").value("next"));

        verify(recommendationService).getRecommendations(
                USER_ID, 30, "easy", List.of("1", "2"), "latest", "daily", "cursor-value", 10);
    }

    // 서비스가 INVALID_INPUT을 던지면 공통 예외 처리로 400을 반환한다.
    @Test
    @DisplayName("추천 목록 잘못된 파라미터 → 400")
    void getRecommendations_잘못된파라미터_400() throws Exception {
        when(recommendationService.getRecommendations(
                eq(USER_ID), eq(0), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/recommendations")
                        .header("Authorization", BEARER)
                        .param("max_minutes", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // 인증 없이 키워드를 요청하면 서비스 실행 전에 401을 반환한다.
    @Test
    @DisplayName("추천 키워드 인증 없음 → 401")
    void getKeywords_인증없음_401() throws Exception {
        mockMvc.perform(get("/recommendations/keywords"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(recommendationKeywordService);
    }

    // 인증된 사용자의 오늘 추천 키워드와 인사이트를 반환한다.
    @Test
    @DisplayName("추천 키워드 조회 → 200")
    void getKeywords_조회_200() throws Exception {
        when(recommendationKeywordService.getKeywords(USER_ID))
                .thenReturn(new RecommendationKeywordsResponse(
                        List.of("고단백", "두부"),
                        "단백질이 부족해요",
                        List.of(new NutritionBalanceItem("단백질", 62, "부족")),
                        LocalDateTime.of(2026, 6, 19, 9, 0)));

        mockMvc.perform(get("/recommendations/keywords").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keywords[0]").value("고단백"))
                .andExpect(jsonPath("$.insight").value("단백질이 부족해요"))
                .andExpect(jsonPath("$.balance[0].label").value("단백질"))
                .andExpect(jsonPath("$.balance[0].percent").value(62))
                .andExpect(jsonPath("$.balance[0].status").value("부족"))
                .andExpect(jsonPath("$.generated_at").exists());

        verify(recommendationKeywordService).getKeywords(USER_ID);
    }
}
