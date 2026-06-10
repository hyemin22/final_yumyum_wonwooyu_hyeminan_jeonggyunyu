package com.yumyum.backend.recipe.controller;

import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeSearchResponse;
import com.yumyum.backend.recipe.dto.RecipeSuggestionListResponse;
import com.yumyum.backend.recipe.service.RecipeService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecipeController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class RecipeControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean RecipeService recipeService;
    @MockitoBean JwtProvider jwtProvider;

    // 인증 없이도 공개 레시피 목록을 조회한다
    @Test
    @DisplayName("비로그인 레시피 목록 조회 성공 → 200")
    void getRecipes_비로그인_성공() throws Exception {
        when(recipeService.getRecipes(
                isNull(), isNull(), isNull(),
                eq("latest"), isNull(), eq(24)))
                .thenReturn(new RecipeListResponse(List.of(), null));

        mockMvc.perform(get("/recipes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.next_cursor").isEmpty());

        verify(recipeService).getRecipes(
                null, null, null, "latest", null, 24);
    }

    // 필터, 정렬, 커서, 페이지 크기 파라미터를 서비스에 전달한다
    @Test
    @DisplayName("레시피 목록 쿼리 파라미터 전달")
    void getRecipes_파라미터전달() throws Exception {
        when(recipeService.getRecipes(
                anyList(), anyList(), eq(30),
                eq("popular"), eq("cursor-value"), eq(36)))
                .thenReturn(new RecipeListResponse(List.of(), null));

        mockMvc.perform(get("/recipes")
                        .queryParam("tags", "한식,고단백")
                        .queryParam("difficulties", "easy", "medium")
                        .queryParam("max_minutes", "30")
                        .queryParam("sort", "popular")
                        .queryParam("cursor", "cursor-value")
                        .queryParam("limit", "36"))
                .andExpect(status().isOk());

        verify(recipeService).getRecipes(
                List.of("한식", "고단백"),
                List.of("easy", "medium"),
                30,
                "popular",
                "cursor-value",
                36);
    }

    // 서비스의 잘못된 입력 예외를 공통 오류 응답으로 반환한다
    @Test
    @DisplayName("잘못된 목록 조건 → 400 INVALID_INPUT")
    void getRecipes_잘못된조건_400() throws Exception {
        when(recipeService.getRecipes(
                isNull(), isNull(), isNull(),
                eq("wrong"), isNull(), eq(24)))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/recipes")
                        .queryParam("sort", "wrong"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 숫자 파라미터의 타입이 잘못되면 공통 잘못된 요청 응답을 반환한다
    @Test
    @DisplayName("페이지 크기 타입 오류 → 400 INVALID_INPUT")
    void getRecipes_limit타입오류_400() throws Exception {
        mockMvc.perform(get("/recipes")
                        .queryParam("limit", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 인증 없이 제목과 필터 조건으로 공개 레시피를 검색한다
    @Test
    @DisplayName("비로그인 레시피 검색 성공 → 200")
    void searchRecipes_비로그인_성공() throws Exception {
        when(recipeService.searchRecipes(
                eq("김치"),
                eq(List.of("한식")),
                eq(List.of("easy", "medium")),
                eq(30),
                eq("popular"),
                isNull(),
                eq(24)))
                .thenReturn(new RecipeSearchResponse(
                        List.of(), 0L, List.of(), null));

        mockMvc.perform(get("/recipes/search")
                        .queryParam("q", "김치")
                        .queryParam("tags", "한식")
                        .queryParam("difficulties", "easy", "medium")
                        .queryParam("max_minutes", "30")
                        .queryParam("sort", "popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.match_count").value(0))
                .andExpect(jsonPath("$.related_tags").isArray())
                .andExpect(jsonPath("$.next_cursor").isEmpty());
    }

    // 인증 없이 공개 레시피 제목 자동완성 목록을 조회한다
    @Test
    @DisplayName("비로그인 제목 자동완성 성공 → 200")
    void getSuggestions_비로그인_성공() throws Exception {
        when(recipeService.getSuggestions("김치", 5))
                .thenReturn(new RecipeSuggestionListResponse(List.of()));

        mockMvc.perform(get("/recipes/search/suggestions")
                        .queryParam("q", "김치"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    // 검색어가 누락되면 잘못된 요청 응답을 반환한다
    @Test
    @DisplayName("검색어 누락 → 400 INVALID_INPUT")
    void searchRecipes_검색어누락_400() throws Exception {
        mockMvc.perform(get("/recipes/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 서비스 검색어 검증 실패를 공통 오류 응답으로 반환한다
    @Test
    @DisplayName("빈 검색어 → 400 INVALID_INPUT")
    void searchRecipes_빈검색어_400() throws Exception {
        when(recipeService.searchRecipes(
                eq(" "),
                isNull(), isNull(), isNull(),
                eq("latest"), isNull(), eq(24)))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(get("/recipes/search")
                        .queryParam("q", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }

    // 자동완성 페이지 크기의 타입이 잘못되면 공통 오류 응답을 반환한다
    @Test
    @DisplayName("자동완성 limit 타입 오류 → 400 INVALID_INPUT")
    void getSuggestions_limit타입오류_400() throws Exception {
        mockMvc.perform(get("/recipes/search/suggestions")
                        .queryParam("q", "김치")
                        .queryParam("limit", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));
    }
}
